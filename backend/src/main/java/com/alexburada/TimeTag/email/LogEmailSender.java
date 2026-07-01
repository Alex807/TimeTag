package com.alexburada.TimeTag.email;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default {@link EmailSender}: it does not send a real email, it just logs it. Active when
 * {@code timetag.email.provider=log} or when the property is absent, so the whole app works
 * end-to-end with no SMTP account. Mirrors
 * {@link com.alexburada.TimeTag.phoneverification.sms.LogSmsSender}.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "timetag.email.provider", havingValue = "log", matchIfMissing = true)
public class LogEmailSender implements EmailSender {

    @Override
    public void send(EmailMessage message) {
        log.info("""
                        [EMAIL] (log provider - not actually sent)
                          To:       {}
                          Reply-To: {}
                          From:     {}
                          Subject:  {}
                        {}""",
                message.to(),
                message.replyTo() == null ? "(none)" : message.replyTo(),
                message.fromName() == null ? "(default)" : message.fromName(),
                message.subject(),
                message.body());
    }
}
