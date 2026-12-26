package com.shashwath.loyalty.exception;

public class InsufficientPointsException extends RuntimeException {

    public InsufficientPointsException(long requested, long available) {
        super("Not enough points: " + requested + " requested, " + available + " available");
    }
}
