package com.alexburada.TimeTag.exception;

public class PhoneCodeAttemptsExceededException extends RuntimeException {
    public PhoneCodeAttemptsExceededException(String message) {
        super(message);
    }
}
