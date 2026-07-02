package com.alexburada.TimeTag.exception;

/**
 * Thrown when an appointment cannot be rescheduled because it is not in the CONFIRMED state.
 */
public class AppointmentNotReschedulableException extends RuntimeException {

    public AppointmentNotReschedulableException(String message) {
        super(message);
    }
}
