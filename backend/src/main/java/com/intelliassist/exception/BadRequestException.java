package com.intelliassist.exception;

/** Business-rule violation caused by the client's input. Mapped to HTTP 400. */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
