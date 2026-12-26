package com.shashwath.loyalty.exception;

import com.shashwath.loyalty.dto.ApiError;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Turns every error into an {@link ApiError}.
 *
 * <p>The parent class maps Spring's own exceptions to the right status. Without it, the catch-all
 * below would turn a 405 into a 500.
 *
 * <p>Never put a rejected value into a response or a log line, because it can be personal data.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final String UNEXPECTED_MESSAGE = "Something went wrong on our side";

    @ExceptionHandler(CustomerNotFoundException.class)
    public ResponseEntity<Object> handleCustomerNotFound(
            CustomerNotFoundException ex, WebRequest request) {
        return respond(ex, HttpStatus.NOT_FOUND, ex.getMessage(), request);
    }

    @ExceptionHandler(DuplicateEmailException.class)
    public ResponseEntity<Object> handleDuplicateEmail(
            DuplicateEmailException ex, WebRequest request) {
        return respond(ex, HttpStatus.CONFLICT, ex.getMessage(), request);
    }

    // 409 and not 400: the request is valid, but it conflicts with the current balance.
    @ExceptionHandler(InsufficientPointsException.class)
    public ResponseEntity<Object> handleInsufficientPoints(
            InsufficientPointsException ex, WebRequest request) {
        return respond(ex, HttpStatus.CONFLICT, ex.getMessage(), request);
    }

    // Covers all lock errors of Spring. The transaction was rolled back, so a retry can never book
    // the points twice. The message of the exception contains SQL, so it is not used.
    @ExceptionHandler(PessimisticLockingFailureException.class)
    public ResponseEntity<Object> handleLockTimeout(
            PessimisticLockingFailureException ex, WebRequest request) {
        String message =
                "This customer is being updated by another request. Please try again.";
        return respond(ex, HttpStatus.CONFLICT, message, request);
    }

    // Log everything, but tell the client nothing: the details could reveal table names, file paths
    // or personal data.
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpected(Exception ex, WebRequest request) {
        return respond(ex, HttpStatus.INTERNAL_SERVER_ERROR, UNEXPECTED_MESSAGE, request);
    }

    // The parent class already handles the exceptions below. A second @ExceptionHandler for one of
    // them would stop the app from starting, so these methods are overridden instead.

    /** A broken rule in the request body. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status,
            WebRequest request) {
        // FieldError also holds the rejected value, so copy only the field and the message.
        Stream<ApiError.FieldError> problems = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> new ApiError.FieldError(error.getField(), error.getDefaultMessage()));
        return invalidFields(ex, problems, headers, status, request);
    }

    /** A broken rule on a single parameter, such as the page number. */
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException ex, HttpHeaders headers, HttpStatusCode status,
            WebRequest request) {
        // Again without the rejected value.
        Stream<ApiError.FieldError> problems = ex.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(error -> new ApiError.FieldError(
                                result.getMethodParameter().getParameterName(),
                                error.getDefaultMessage())));
        return invalidFields(ex, problems, headers, status, request);
    }

    // Validation runs in no fixed order. Sorting keeps the response stable.
    private ResponseEntity<Object> invalidFields(
            Exception ex, Stream<ApiError.FieldError> problems, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        List<ApiError.FieldError> fieldErrors = problems
                .sorted(Comparator.comparing(ApiError.FieldError::field)
                        .thenComparing(ApiError.FieldError::message))
                .toList();
        ApiError body = apiError(status, "Some fields are not valid", request, fieldErrors);
        return handleExceptionInternal(ex, body, headers, status, request);
    }

    /** A body that is missing, malformed or has a value of the wrong type. */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex, HttpHeaders headers, HttpStatusCode status,
            WebRequest request) {
        // The message of the exception can quote the body, so it is not used.
        String message =
                "The request body is missing, is not valid JSON, or has a value of the wrong type";
        ApiError body = apiError(status, message, request, List.of());
        return handleExceptionInternal(ex, body, headers, status, request);
    }

    /** A value of the wrong type, such as "abc" for an id. */
    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException ex, HttpHeaders headers, HttpStatusCode status,
            WebRequest request) {
        String message = "The value for '" + ex.getPropertyName() + "' is not valid";
        return handleExceptionInternal(
                ex, apiError(status, message, request, List.of()), headers, status, request);
    }

    // Spring uses one of two exceptions for an unknown address, depending on the settings.

    @Override
    protected ResponseEntity<Object> handleNoResourceFoundException(
            NoResourceFoundException ex, HttpHeaders headers, HttpStatusCode status,
            WebRequest request) {
        return unknownAddress(ex, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleNoHandlerFoundException(
            NoHandlerFoundException ex, HttpHeaders headers, HttpStatusCode status,
            WebRequest request) {
        return unknownAddress(ex, headers, status, request);
    }

    private ResponseEntity<Object> unknownAddress(
            Exception ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ApiError body = apiError(
                status, "There is no endpoint at this address", request, List.of());
        return handleExceptionInternal(ex, body, headers, status, request);
    }

    // All handlers end up here, including those of the parent class, so every answer is an
    // ApiError.
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode,
            WebRequest request) {
        if (statusCode.is5xxServerError()) {
            logger.error("Request failed with status " + statusCode.value(), ex);
        }

        ApiError apiError = body instanceof ApiError ready
                ? ready
                : apiError(statusCode, messageFor(ex, statusCode), request, List.of());

        // Keep Spring's headers, such as "Allow" for a 405. The content type is fixed, because a
        // client that does not accept JSON would otherwise get no ApiError.
        HttpHeaders jsonHeaders = new HttpHeaders();
        jsonHeaders.putAll(headers);
        jsonHeaders.setContentType(MediaType.APPLICATION_JSON);

        return super.handleExceptionInternal(ex, apiError, jsonHeaders, statusCode, request);
    }

    private ResponseEntity<Object> respond(
            Exception ex, HttpStatus status, String message, WebRequest request) {
        return handleExceptionInternal(
                ex, apiError(status, message, request, List.of()), new HttpHeaders(), status, request);
    }

    // For Spring errors without a method of their own, such as a 405.
    private String messageFor(Exception ex, HttpStatusCode status) {
        if (status.is5xxServerError()) {
            return UNEXPECTED_MESSAGE;
        }
        if (ex instanceof ErrorResponse springError && springError.getBody().getDetail() != null) {
            return springError.getBody().getDetail();
        }
        return "The request is not valid";
    }

    private ApiError apiError(
            HttpStatusCode status, String message, WebRequest request,
            List<ApiError.FieldError> fieldErrors) {
        return new ApiError(
                Instant.now(),
                status.value(),
                HttpStatus.valueOf(status.value()).getReasonPhrase(),
                message,
                ((ServletWebRequest) request).getRequest().getRequestURI(),
                fieldErrors);
    }
}
