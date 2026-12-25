package com.shashwath.loyalty.exception;

/**
 * Thrown when someone asks for a customer id that does not exist.
 *
 * <p>WHY an exception and not null: a caller can forget to check for null, and the program then
 * fails later in a confusing place. An exception stops at once and says what is wrong.
 *
 * <p>GlobalExceptionHandler turns it into a 404 Not Found, the standard HTTP answer when the address
 * is valid but nothing is there.
 */
public class CustomerNotFoundException extends RuntimeException {

    // An id is only a number and not personal data, so it is safe to put in the message.
    public CustomerNotFoundException(Long id) {
        super("No customer with id " + id);
    }
}
