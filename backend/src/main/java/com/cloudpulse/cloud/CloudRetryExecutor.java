package com.cloudpulse.cloud;

import com.cloudpulse.common.exception.CloudIntegrationException;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

/**
 * Executes external cloud API calls with bounded exponential backoff retries.
 */
@Component
public class CloudRetryExecutor {

    public <T> T executeWithRetry(String operationName, int maxAttempts, long initialDelayMs, Supplier<T> action) {
        Throwable lastFailure = null;
        long delay = initialDelayMs;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                return action.get();
            } catch (RuntimeException ex) {
                lastFailure = ex;
                if (attempt == maxAttempts) {
                    break;
                }
                try {
                    Thread.sleep(delay);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new CloudIntegrationException("Interrupted during retry for " + operationName, ie);
                }
                delay = Math.min(delay * 2, 4000L);
            }
        }
        throw new CloudIntegrationException(
                "Cloud operation '" + operationName + "' failed after " + maxAttempts + " attempts: "
                        + (lastFailure != null ? lastFailure.getMessage() : "unknown error"),
                lastFailure
        );
    }
}
