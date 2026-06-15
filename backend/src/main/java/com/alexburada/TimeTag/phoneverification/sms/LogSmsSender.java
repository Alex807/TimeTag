package com.alexburada.TimeTag.phoneverification.sms;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default {@link SmsSender}: it does not send a real SMS, it just logs the
 * message (mirroring the existing {@code EmailNotificationService} stub). Active
 * when {@code timetag.sms.provider=log} or when the property is absent, so the
 * whole verification flow works end-to-end with no external account.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "timetag.sms.provider", havingValue = "log", matchIfMissing = true)
public class LogSmsSender implements SmsSender {

    @Override
    public void send(String e164PhoneNumber, String messageBody) {
        log.info("[SMS] to {} : {}", e164PhoneNumber, messageBody);
    }
}
