package com.lseg.publisher.lseg;

/**
 * Failure while resolving a chain RIC via {@link LsegChainReader} (timeout, stream closed, parse error).
 */
public class ChainReadException extends RuntimeException {

    public ChainReadException(String message) {
        super(message);
    }

    public ChainReadException(String message, Throwable cause) {
        super(message, cause);
    }
}
