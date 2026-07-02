package com.alexburada.TimeTag.email;

/**
 * Abstraction over email delivery. Callers depend only on this interface; the active
 * implementation is chosen by the {@code timetag.email.provider} property, so swapping between the
 * log stub and real SMTP needs no code change. Mirrors
 * {@link com.alexburada.TimeTag.phoneverification.sms.SmsSender}.
 */
public interface EmailSender {

    /**
     * Sends one email. Implementations may throw
     * {@link com.alexburada.TimeTag.exception.EmailDeliveryException} on failure.
     */
    void send(EmailMessage message);
}
