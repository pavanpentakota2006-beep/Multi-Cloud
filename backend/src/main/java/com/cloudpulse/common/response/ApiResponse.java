package com.cloudpulse.common.response;

import java.time.Instant;

public record ApiResponse<T>(
        boolean success,
        String message,
        T data,
        Instant timestamp,
        boolean demoMode
) {
    public static <T> ApiResponse<T> ok(String message, T data, boolean demoMode) {
        return new ApiResponse<>(true, message, data, Instant.now(), demoMode);
    }

    public static <T> ApiResponse<T> ok(String message, T data) {
        return new ApiResponse<>(true, message, data, Instant.now(), false);
    }

    public static <T> ApiResponse<T> error(String message) {
        return new ApiResponse<>(false, message, null, Instant.now(), false);
    }
}
