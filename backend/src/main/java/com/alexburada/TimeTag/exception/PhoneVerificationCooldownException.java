package com.alexburada.TimeTag.exception;

public class PhoneVerificationCooldownException extends RuntimeException {
    public PhoneVerificationCooldownException(String message) {
        super(message);
    }
}
