package com.alexburada.TimeTag.email;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Configuration for outgoing email, bound from the {@code timetag.email} section of
 * {@code application.yml}. The SMTP connection (host/port/credentials) uses Spring's standard
 * {@code spring.mail.*}; the From address is that same authenticated account, so this only holds
 * the sender choice and the default "From" display name.
 *
 * <p>Mirrors {@link com.alexburada.TimeTag.phoneverification.sms.SmsProperties}: the provider
 * property picks the {@link EmailSender} implementation ({@code log} vs {@code smtp}).
 */
@Component
@ConfigurationProperties(prefix = "timetag.email")
@Getter
@Setter
public class EmailProperties {

    /** Which EmailSender implementation to use: {@code log} (default) or {@code smtp}. */
    private String provider = "log";

    /** Default "From" display name, used when a message does not set its own (e.g. the employee's). */
    private String fromName = "TimeTag";
}
