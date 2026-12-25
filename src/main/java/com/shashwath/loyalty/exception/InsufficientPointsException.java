package com.shashwath.loyalty.exception;

/**
 * Thrown when a customer tries to redeem more points than they have.
 *
 * <p>WHY its own class and not IllegalArgumentException: a wrong argument is a mistake in our code,
 * but this is a normal situation that we expect to happen. With its own type,
 * GlobalExceptionHandler can recognise it and answer with a 409 Conflict.
 */
public class InsufficientPointsException extends RuntimeException {

    // Both numbers are in the message, so that the client can see how many points are missing.
    // They are not personal data, and the customer can already read their own balance.
    public InsufficientPointsException(long requested, long available) {
        super("Not enough points: " + requested + " requested, " + available + " available");
    }
}
