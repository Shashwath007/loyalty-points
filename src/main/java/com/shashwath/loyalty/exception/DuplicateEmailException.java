package com.shashwath.loyalty.exception;

public class DuplicateEmailException extends RuntimeException {

    // Leaves out the email address, because messages often end up in logs.
    public DuplicateEmailException() {
        super("A customer with this email already exists");
    }
}
