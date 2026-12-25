package com.shashwath.loyalty.dto;

import java.time.Instant;
import java.util.List;

/**
 * The JSON we send back for every error.
 *
 * <p>WHY one shape for all errors: the frontend needs only one piece of code to show any of them.
 *
 * <p>Spring also has a standard error format called ProblemDetail (RFC 9457). We use our own small
 * record because it is easy to read and easy to show in React.
 *
 * @param timestamp when the error happened
 * @param status the HTTP status code, such as 404
 * @param error the standard name of that status, such as "Not Found"
 * @param message what went wrong, in words a person can understand
 * @param path the address that was called
 * @param fieldErrors one entry per invalid field. It is an empty list, never null, when the error is
 *     not about fields. WHY: the shape stays the same, so the frontend can always loop over it.
 */
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        List<FieldError> fieldErrors) {

    /**
     * One problem with one field. It is nested here because it is only ever used inside an ApiError.
     *
     * <p>WHY there is no "rejected value": the value can be personal data, such as a mistyped email.
     */
    public record FieldError(String field, String message) {
    }
}
