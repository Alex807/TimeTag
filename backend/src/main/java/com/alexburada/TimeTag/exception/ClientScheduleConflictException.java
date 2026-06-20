package com.alexburada.TimeTag.exception;

/**
 * Thrown when the client already has a confirmed appointment overlapping the requested window,
 * even at a different business (a client cannot be in two places at once).
 */
public class ClientScheduleConflictException extends RuntimeException {

    public ClientScheduleConflictException(String message) {
        super(message);
    }
}
