package com.alexburada.TimeTag.exception;

public class InvalidPhoneCodeException extends RuntimeException {
    public InvalidPhoneCodeException(String message) {
        super(message);
    }
}
