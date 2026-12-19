package com.intelliassist.exception;

/** The AI provider (Gemini) is not configured, unreachable or returned an error. Mapped to HTTP 503. */
public class AiServiceException extends RuntimeException {

    public AiServiceException(String message) {
        super(message);
    }

    public AiServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
