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
 * Turns every error in the app into an {@link ApiError}.
 *
 * <p>{@code @RestControllerAdvice} makes this class apply to all controllers, and sends what its
 * methods return as JSON. WHY one place: controllers and services can simply throw, and nobody has
 * to remember how an error should look.
 *
 * <p>"extends" means that this class inherits from another one, like
 * {@code class GlobalExceptionHandler(ResponseEntityExceptionHandler):} in Python.
 *
 * <p>WHY we extend ResponseEntityExceptionHandler: it already knows Spring's own errors, such as a
 * wrong HTTP method or broken JSON, and the right status code for each. Without it, our catch-all
 * method at the bottom would also catch those, and a 405 would wrongly become a 500.
 *
 * <p>A rule for this whole class: never put a rejected value in a response or a log line. It can be
 * personal data, such as a mistyped email.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final String UNEXPECTED_MESSAGE = "Something went wrong on our side";

    // ---------------------------------------------------------------------------------------
    // Our own exceptions
    // ---------------------------------------------------------------------------------------

    // @ExceptionHandler says which exception a method handles, like
    // @app.exception_handler(CustomerNotFoundException) in FastAPI.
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

    // WHY 409 Conflict and not 400: a 400 means that the request itself is wrong. This request is
    // fine, but it clashes with the current balance. The same request could work later, after the
    // customer has earned more points.
    @ExceptionHandler(InsufficientPointsException.class)
    public ResponseEntity<Object> handleInsufficientPoints(
            InsufficientPointsException ex, WebRequest request) {
        return respond(ex, HttpStatus.CONFLICT, ex.getMessage(), request);
    }

    // Another request kept the customer's row locked for too long, so this one gave up waiting.
    // This is the parent class of Spring's lock errors, so it covers all of them.
    //
    // WHY we may tell the client to try again: the transaction was undone and nothing was saved.
    // Sending the same request again can therefore never add or take the points twice.
    //
    // We do not use the exception's own message, because it contains SQL.
    @ExceptionHandler(PessimisticLockingFailureException.class)
    public ResponseEntity<Object> handleLockTimeout(
            PessimisticLockingFailureException ex, WebRequest request) {
        String message =
                "This customer is being updated by another request. Please try again.";
        return respond(ex, HttpStatus.CONFLICT, message, request);
    }

    // The catch-all. Spring always picks the most specific handler, so this one only runs when
    // nothing else fits. That usually means there is a bug in our code.
    //
    // WHY we log everything but tell the client nothing: we need the stack trace to fix the
    // problem. The client cannot use it, and it could reveal table names, file paths or personal
    // data to an attacker.
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpected(Exception ex, WebRequest request) {
        return respond(ex, HttpStatus.INTERNAL_SERVER_ERROR, UNEXPECTED_MESSAGE, request);
    }

    // ---------------------------------------------------------------------------------------
    // Spring's own exceptions
    //
    // The parent class already has an @ExceptionHandler for these, which calls one method per
    // error. We replace those methods. WHY not add our own @ExceptionHandler: there would be two
    // handlers for the same exception, and Spring would refuse to start.
    //
    // @Override says "this replaces a method of the parent class". In Python you simply define a
    // method with the same name. Here, the compiler also checks that the parent really has such
    // a method, so a typing mistake is caught at once.
    // ---------------------------------------------------------------------------------------

    /** A rule on the request body, such as {@code @NotBlank} or {@code @Email}, was broken. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status,
            WebRequest request) {
        // Spring's own FieldError also holds the rejected value, so we copy only the name of the
        // field and the message.
        Stream<ApiError.FieldError> problems = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> new ApiError.FieldError(error.getField(), error.getDefaultMessage()));
        return invalidFields(ex, problems, headers, status, request);
    }

    /**
     * A rule on a single parameter, such as {@code @Min} on the page number, was broken.
     *
     * <p>WHY this is a second method: Spring uses one exception for rules inside a request body and
     * another one for rules written directly on a parameter. The client should not notice that, so
     * both give the same kind of answer.
     */
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException ex, HttpHeaders headers, HttpStatusCode status,
            WebRequest request) {
        // There is one result per parameter, and each result can hold several broken rules.
        // flatMap puts them all into one flat stream, like a list comprehension with two "for"
        // parts in Python. Again we copy only the name and the message, never the value.
        Stream<ApiError.FieldError> problems = ex.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(error -> new ApiError.FieldError(
                                result.getMethodParameter().getParameterName(),
                                error.getDefaultMessage())));
        return invalidFields(ex, problems, headers, status, request);
    }

    // The part that both methods above share.
    // WHY we sort: the rules run in no fixed order. Sorting gives the same answer every time.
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

    /** The JSON body is missing or broken, or has a wrong type, such as 10.5 for a whole number. */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex, HttpHeaders headers, HttpStatusCode status,
            WebRequest request) {
        // The exception's own message can quote parts of the body, so we do not use it.
        String message =
                "The request body is missing, is not valid JSON, or has a value of the wrong type";
        ApiError body = apiError(status, message, request, List.of());
        return handleExceptionInternal(ex, body, headers, status, request);
    }

    /** A value has the wrong type, such as "abc" where the id should be a number. */
    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException ex, HttpHeaders headers, HttpStatusCode status,
            WebRequest request) {
        // getPropertyName is the name of the parameter in our controller, such as "id".
        String message = "The value for '" + ex.getPropertyName() + "' is not valid";
        return handleExceptionInternal(
                ex, apiError(status, message, request, List.of()), headers, status, request);
    }

    // Spring has two exceptions for an unknown address. Which one it uses depends on the
    // settings, so we give both the same answer.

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

    // Every error above, and every other Spring error, ends up here. So this is the one place
    // that makes sure the answer is an ApiError.
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode,
            WebRequest request) {
        // A 5xx status means the fault is on our side, so we need the details in the log.
        // "logger" is inherited from the parent class.
        if (statusCode.is5xxServerError()) {
            logger.error("Request failed with status " + statusCode.value(), ex);
        }

        // "instanceof ApiError ready" checks the type and gives the value a name in one step,
        // like isinstance(body, ApiError) in Python.
        ApiError apiError = body instanceof ApiError ready
                ? ready
                : apiError(statusCode, messageFor(ex, statusCode), request, List.of());

        // We keep Spring's headers, because some are useful: a 405 has an "Allow" header that
        // lists the methods that do work.
        // WHY we set the content type: without it, a client that asks for something other than
        // JSON would get no ApiError at all.
        HttpHeaders jsonHeaders = new HttpHeaders();
        jsonHeaders.putAll(headers);
        jsonHeaders.setContentType(MediaType.APPLICATION_JSON);

        // "super" calls the version in the parent class, like super() in Python.
        return super.handleExceptionInternal(ex, apiError, jsonHeaders, statusCode, request);
    }

    // ---------------------------------------------------------------------------------------
    // Small helpers
    // ---------------------------------------------------------------------------------------

    private ResponseEntity<Object> respond(
            Exception ex, HttpStatus status, String message, WebRequest request) {
        return handleExceptionInternal(
                ex, apiError(status, message, request, List.of()), new HttpHeaders(), status, request);
    }

    // The message for Spring errors that have no method of their own above, such as a 405.
    // Spring describes them in a short sentence, for example "Method 'DELETE' is not supported."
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
                // WebRequest is a general type. The version used for HTTP also knows the path.
                ((ServletWebRequest) request).getRequest().getRequestURI(),
                fieldErrors);
    }
}
