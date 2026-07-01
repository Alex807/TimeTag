package com.alexburada.TimeTag.exception;

/**
 * Thrown when an outgoing email cannot be delivered (SMTP failure). Mirrors
 * {@link SmsDeliveryException}; handled as 502 Bad Gateway.
 */
public class EmailDeliveryException extends RuntimeException {
    public EmailDeliveryException(String message) {
        super(message);
    }
}
