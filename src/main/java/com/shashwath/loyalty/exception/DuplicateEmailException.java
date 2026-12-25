package com.shashwath.loyalty.exception;

/**
 * Thrown when someone tries to create a customer with an email that is already in use.
 *
 * <p>WHY our own exception: its name says exactly what went wrong, and other code can react to this
 * one problem.
 *
 * <p>WHY RuntimeException: Java does not force every caller to catch it or declare it, so it behaves
 * like a normal Python exception.
 *
 * <p>GlobalExceptionHandler turns it into a 409 Conflict, which means the request is fine by itself
 * but clashes with data we already have. WHY the status is not set here: this class describes a
 * business problem, and it does not need to know about HTTP.
 */
public class DuplicateEmailException extends RuntimeException {

    // The message leaves out the email address, because messages often end up in logs and an
    // email is personal data.
    public DuplicateEmailException() {
        super("A customer with this email already exists");
    }
}
