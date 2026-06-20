package com.alexburada.TimeTag.exception;

/**
 * Thrown when trying to assign an employee to a service that belongs to a different business.
 */
public class EmployeeServiceMismatchException extends RuntimeException {

    public EmployeeServiceMismatchException(String message) {
        super(message);
    }
}
