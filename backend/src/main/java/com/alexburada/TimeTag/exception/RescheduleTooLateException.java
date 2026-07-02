package com.alexburada.TimeTag.exception;

/**
 * Thrown when a client tries to reschedule too close to the appointment — inside the minimum
 * advance-notice window. Owners are not subject to this rule.
 */
public class RescheduleTooLateException extends RuntimeException {

    public RescheduleTooLateException(String message) {
        super(message);
    }
}
