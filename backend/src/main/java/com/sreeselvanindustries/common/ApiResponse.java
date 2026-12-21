package com.sreeselvanindustries.common;

import java.time.Instant;
import java.util.UUID;

public record ApiResponse<T>(
        boolean success,
        String message,
        T data,
        Instant timestamp,
        String traceId
) {
    public static <T> ApiResponse<T> ok(String message, T data) {
        return new ApiResponse<>(true, message, data, Instant.now(), UUID.randomUUID().toString());
    }

    public static <T> ApiResponse<T> error(String message, T data) {
        return new ApiResponse<>(false, message, data, Instant.now(), UUID.randomUUID().toString());
    }
}
