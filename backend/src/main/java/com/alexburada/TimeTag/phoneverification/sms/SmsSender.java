package com.alexburada.TimeTag.phoneverification.sms;

/**
 * Abstraction over SMS delivery. The verification logic depends only on this
 * interface; the active implementation is chosen by the
 * {@code timetag.sms.provider} property, so swapping providers (e.g. log vs.
 * Twilio) needs no code change.
 */
public interface SmsSender {

    /**
     * Sends an SMS message.
     *
     * @param e164PhoneNumber recipient number in E.164 form (e.g. +407XXXXXXXX)
     * @param messageBody     the text to send
     */
    void send(String e164PhoneNumber, String messageBody);
}
