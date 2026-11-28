package com.interview.spring.web.exception;

/** Thrown when a unique value already exists; mapped to HTTP 409 by GlobalExceptionHandler. */
public class DuplicateResourceException extends RuntimeException {

    public DuplicateResourceException(String message) {
        super(message);
    }
}
