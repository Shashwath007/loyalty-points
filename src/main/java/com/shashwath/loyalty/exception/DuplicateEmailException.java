package com.shashwath.loyalty.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Thrown when someone tries to create a customer with an email that is already in use.
 *
 * <p>WHY our own exception: its name says exactly what went wrong, and other code can react to this
 * one problem.
 *
 * <p>WHY RuntimeException: Java does not force every caller to catch it or declare it, so it behaves
 * like a normal Python exception.
 *
 * <p>{@code @ResponseStatus} tells Spring which HTTP status to send when a controller lets this
 * exception through, similar to {@code raise HTTPException(status_code=409)} in FastAPI. 409
 * Conflict means the request is fine by itself, but clashes with data we already have.
 *
 * <p>Step 6 will replace this annotation with a global handler, so that all errors look the same.
 */
@ResponseStatus(HttpStatus.CONFLICT)
public class DuplicateEmailException extends RuntimeException {

    // The message leaves out the email address, because messages often end up in logs and an
    // email is personal data.
    public DuplicateEmailException() {
        super("A customer with this email already exists");
    }
}
