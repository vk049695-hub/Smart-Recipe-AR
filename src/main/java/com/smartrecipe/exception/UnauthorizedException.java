package com.smartrecipe.exception;

/** Thrown when login credentials are wrong. Mapped to HTTP 401. */
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
