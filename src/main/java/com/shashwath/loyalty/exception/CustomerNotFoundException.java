package com.shashwath.loyalty.exception;

public class CustomerNotFoundException extends RuntimeException {

    public CustomerNotFoundException(Long id) {
        super("No customer with id " + id);
    }
}
