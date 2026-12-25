package com.shashwath.loyalty.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Thrown when someone asks for a customer id that does not exist.
 *
 * <p>WHY an exception and not null: a caller can forget to check for null, and the program then
 * fails later in a confusing place. An exception stops at once and says what is wrong.
 *
 * <p>404 Not Found is the standard HTTP answer when the address is valid but nothing is there.
 *
 * <p>Step 6 will replace this annotation with a global handler, so that all errors look the same.
 */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class CustomerNotFoundException extends RuntimeException {

    // An id is only a number and not personal data, so it is safe to put in the message.
    public CustomerNotFoundException(Long id) {
        super("No customer with id " + id);
    }
}
