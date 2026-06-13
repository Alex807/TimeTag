package com.alexburada.TimeTag.exception;

import java.time.Instant;
import java.util.List;

public record ErrorResponse(
        int status,
        String error,
        String message,
        List<String> validationErrors,
        Instant timestamp
) {
    public static ErrorResponse of(int status, String error, String message) {
        return new ErrorResponse(status, error, message, List.of(), Instant.now());
    }

    public static ErrorResponse ofValidation(int status, String error, String message, List<String> validationErrors) {
        return new ErrorResponse(status, error, message, validationErrors, Instant.now());
    }
}
