package com.alexburada.TimeTag.exception;

/**
 * Thrown when a requested booking time is no longer a free slot for the employee
 * (already taken, outside working hours, in the past, or off the slot grid).
 */
public class SlotUnavailableException extends RuntimeException {

    public SlotUnavailableException(String message) {
        super(message);
    }
}
