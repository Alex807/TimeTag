package com.alexburada.TimeTag.exception;

/**
 * Thrown when a caller tries to act on an appointment that is not theirs.
 */
public class AppointmentAccessException extends RuntimeException {

    public AppointmentAccessException(String message) {
        super(message);
    }
}
