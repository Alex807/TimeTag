package com.alexburada.TimeTag.exception;

public class RegistrationAlreadyProcessedException extends RuntimeException {
    public RegistrationAlreadyProcessedException(String message) {
        super(message);
    }
}

