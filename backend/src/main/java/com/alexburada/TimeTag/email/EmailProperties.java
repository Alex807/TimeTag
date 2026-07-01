package com.alexburada.TimeTag.email;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Configuration for outgoing email, bound from the {@code timetag.email} section of
 * {@code application.yml}. The SMTP connection itself (host/port/credentials) uses Spring's
 * standard {@code spring.mail.*}; this only selects the sender and the visible "From" identity.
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

    /**
     * The address every message is sent from. For Gmail this must be the authenticated account —
     * Gmail rewrites any other From to it — so the employee's identity travels in the display name
     * and Reply-To instead.
     */
    private String fromAddress = "no-reply@timetag.local";

    /** Default "From" display name, used when a message does not set its own. */
    private String fromName = "TimeTag";
}
