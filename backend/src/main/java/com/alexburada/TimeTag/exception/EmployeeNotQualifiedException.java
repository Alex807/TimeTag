package com.alexburada.TimeTag.exception;

/**
 * Thrown when a requested employee is not assigned to (cannot perform) the given service.
 */
public class EmployeeNotQualifiedException extends RuntimeException {

    public EmployeeNotQualifiedException(String message) {
        super(message);
    }
}
