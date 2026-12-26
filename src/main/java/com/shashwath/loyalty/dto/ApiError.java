package com.shashwath.loyalty.dto;

import java.time.Instant;
import java.util.List;

/**
 * The JSON of every error.
 *
 * @param fieldErrors one entry per invalid field, and an empty list (never null) for other errors
 */
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        List<FieldError> fieldErrors) {

    /** Leaves out the rejected value, because it can be personal data such as a mistyped email. */
    public record FieldError(String field, String message) {
    }
}
