package com.alexburada.TimeTag.exception;

public class PhoneCodeExpiredException extends RuntimeException {
    public PhoneCodeExpiredException(String message) {
        super(message);
    }
}
