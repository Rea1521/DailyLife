package com.dailylife.common.error;

import java.time.Instant;
import java.util.List;

/** Standard error body (SADS 12.1). */
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        List<FieldError> details,
        String path,
        String requestId) {

    public record FieldError(String field, String message) {
    }
}
