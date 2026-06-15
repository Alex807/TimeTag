package com.alexburada.TimeTag.phoneverification.sms;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Configuration for SMS phone verification, bound from the {@code timetag.sms}
 * section of {@code application.yml}.
 *
 * <p>Uses {@code @Getter/@Setter} rather than {@code @Data} on purpose: a
 * generated {@code toString()} would leak the Twilio auth token into logs.
 */
@Component
@ConfigurationProperties(prefix = "timetag.sms")
@Getter
@Setter
public class SmsProperties {

    /** Which SmsSender implementation to use: {@code log} (default) or {@code twilio}. */
    private String provider = "log";

    /** Number of digits in the generated verification code. */
    private int codeLength = 6;

    /** How long a code stays valid, in seconds (default 5 minutes). */
    private long codeTtlSeconds = 300;

    /** Maximum number of submission attempts before a code is rejected. */
    private int maxAttempts = 5;

    /** Minimum gap between sending two codes to the same employee, in seconds. */
    private long resendCooldownSeconds = 60;

    /** Twilio credentials, only used when {@code provider=twilio}. */
    private Twilio twilio = new Twilio();

    @Getter
    @Setter
    public static class Twilio {
        private String accountSid;
        private String authToken;
        /** The trial sending number, in E.164 form. */
        private String fromNumber;
    }
}
