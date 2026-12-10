package com.training.employeemanagement.common;

import java.time.Instant;
import java.util.Map;

public record ErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        Map<String, String> messages
) {
    public static ErrorResponse of(int status, String error, String message) {
        return new ErrorResponse(Instant.now(), status, error, message, null);
    }

    public static ErrorResponse validation(int status, String error, Map<String, String> messages) {
        return new ErrorResponse(Instant.now(), status, error, "Validation failed", messages);
    }
}
