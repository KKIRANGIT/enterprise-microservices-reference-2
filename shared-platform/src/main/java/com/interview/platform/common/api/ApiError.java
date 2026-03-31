package com.interview.platform.common.api;

import java.time.Instant;
import java.util.List;

public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        String correlationId,
        List<String> details
) {
    public static ApiError of(int status, String error, String message, String path, String correlationId, List<String> details) {
        return new ApiError(Instant.now(), status, error, message, path, correlationId, details);
    }
}
