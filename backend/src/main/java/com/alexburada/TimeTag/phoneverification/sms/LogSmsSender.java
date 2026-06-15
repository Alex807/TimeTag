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
        // Print a 5-line banner so the code stands out instead of a tiny log line:
        // lines 1 and 5 are borders, lines 2-4 are the text area, and the SMS info
        // is written on line 3 (the middle of the five).
        log.info("{}", banner("SMS to " + e164PhoneNumber + " : " + messageBody));
    }

    /**
     * Builds a 5-line ASCII banner around the given text. ASCII (+ - |) is used on
     * purpose so it renders correctly in the Windows/PowerShell console, where
     * Unicode box-drawing characters often appear garbled.
     */
    private String banner(String text) {
        int padding = 3;
        int inner = text.length() + padding * 2;
        String nl = System.lineSeparator();

        String border = "+" + "-".repeat(inner) + "+";
        String empty = "|" + " ".repeat(inner) + "|";
        String message = "|" + " ".repeat(padding) + text + " ".repeat(padding) + "|";

        // Leading newline so the banner starts on a fresh line below the log prefix.
        return nl + border  // line 1: top border
                + nl + empty    // line 2: text area (blank)
                + nl + message  // line 3: the SMS info
                + nl + empty    // line 4: text area (blank)
                + nl + border;  // line 5: bottom border
    }
}
