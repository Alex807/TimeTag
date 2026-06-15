package com.alexburada.TimeTag.phoneverification.sms;

import com.alexburada.TimeTag.exception.SmsDeliveryException;
import com.twilio.Twilio;
import com.twilio.exception.ApiException;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Real SMS delivery via Twilio. Active only when {@code timetag.sms.provider=twilio};
 * otherwise {@link LogSmsSender} is used and this class is never instantiated.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "timetag.sms.provider", havingValue = "twilio")
public class TwilioSmsSender implements SmsSender {

    private final SmsProperties smsProperties;

    /**
     * Validates credentials and initializes the Twilio client once at startup, so
     * a misconfigured {@code provider=twilio} fails fast rather than on first send.
     */
    @PostConstruct
    void init() {
        SmsProperties.Twilio twilio = smsProperties.getTwilio();
        if (!StringUtils.hasText(twilio.getAccountSid())
                || !StringUtils.hasText(twilio.getAuthToken())
                || !StringUtils.hasText(twilio.getFromNumber())) {
            throw new IllegalStateException(
                    "timetag.sms.provider=twilio requires TWILIO_ACCOUNT_SID, "
                            + "TWILIO_AUTH_TOKEN and TWILIO_FROM_NUMBER to be set.");
        }
        Twilio.init(twilio.getAccountSid(), twilio.getAuthToken());
    }

    @Override
    public void send(String e164PhoneNumber, String messageBody) {
        try {
            Message.creator(
                    new PhoneNumber(e164PhoneNumber),
                    new PhoneNumber(smsProperties.getTwilio().getFromNumber()),
                    messageBody
            ).create();
        } catch (ApiException ex) {
            // Log the real cause for the developer; return a generic message to the caller.
            log.error("Twilio SMS delivery failed for {}: {}", e164PhoneNumber, ex.getMessage());
            throw new SmsDeliveryException("Could not send the verification SMS. Please try again later.");
        }
    }
}
