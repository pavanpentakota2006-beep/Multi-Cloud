package com.cloudpulse.common.exception;

public class CloudIntegrationException extends RuntimeException {
    public CloudIntegrationException(String message, Throwable cause) {
        super(message, cause);
    }

    public CloudIntegrationException(String message) {
        super(message);
    }
}
