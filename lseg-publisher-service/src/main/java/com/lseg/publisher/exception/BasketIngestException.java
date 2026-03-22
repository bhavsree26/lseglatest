package com.lseg.publisher.exception;

/**
 * Thrown when a basket message cannot be parsed or routed; typically not retryable without fixing the payload.
 */
public class BasketIngestException extends RuntimeException {

    public BasketIngestException(String message, Throwable cause) {
        super(message, cause);
    }
}
