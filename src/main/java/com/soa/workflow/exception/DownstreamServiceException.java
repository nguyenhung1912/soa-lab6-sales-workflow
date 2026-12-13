package com.soa.workflow.exception;

/**
 * Exception for downstream service errors.
 */
public class DownstreamServiceException extends RuntimeException {

    private final int statusCode;

    public DownstreamServiceException(int statusCode, String message) {
        super(message);
        this.statusCode = statusCode;
    }

    public DownstreamServiceException(int statusCode, String message, Throwable cause) {
        super(message, cause);
        this.statusCode = statusCode;
    }

    public int getStatusCode() {
        return statusCode;
    }
}
