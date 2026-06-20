package com.alexburada.TimeTag.exception;

/**
 * Thrown when an appointment cannot be cancelled because it is not in the CONFIRMED state.
 */
public class AppointmentNotCancellableException extends RuntimeException {

    public AppointmentNotCancellableException(String message) {
        super(message);
    }
}
