package com.alexburada.TimeTag.exception;

/**
 * Thrown when an employee tries to re-send an appointment reminder before the cooldown has elapsed.
 * Handled as 429 Too Many Requests, mirroring {@link PhoneVerificationCooldownException}.
 */
public class ReminderCooldownException extends RuntimeException {
    public ReminderCooldownException(String message) {
        super(message);
    }
}
