package com.alexburada.TimeTag.exception;

/**
 * Thrown when a reminder cannot be sent for an appointment because it is not CONFIRMED or its start
 * time is already in the past.
 */
public class AppointmentNotRemindableException extends RuntimeException {

    public AppointmentNotRemindableException(String message) {
        super(message);
    }
}
