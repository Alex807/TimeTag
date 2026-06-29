package com.alexburada.TimeTag.exception;

/**
 * Thrown when a caller who is not a configured administrator attempts an admin-only operation
 * (e.g. the system-data wipe). Mapped to 403 Forbidden by {@link GlobalExceptionHandler}.
 */
public class AdminAccessDeniedException extends RuntimeException {
    public AdminAccessDeniedException(String message) {
        super(message);
    }
}
