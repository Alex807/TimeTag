package com.alexburada.TimeTag.email;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Default {@link EmailSender}: it does not send a real email, it just logs it inside an ASCII box
 * (mirroring {@link com.alexburada.TimeTag.phoneverification.sms.LogSmsSender}). Active when
 * {@code timetag.email.provider=log} or when the property is absent, so the whole app works
 * end-to-end with no SMTP account.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "timetag.email.provider", havingValue = "log", matchIfMissing = true)
public class LogEmailSender implements EmailSender {

    private final EmailProperties emailProperties;

    @Override
    public void send(EmailMessage message) {
        // Show the same "From" the real sender would use: the message's own display name, or the
        // configured default (timetag.email.from-name) when it sets none.
        String fromName = StringUtils.hasText(message.fromName())
                ? message.fromName()
                : emailProperties.getFromName();

        List<String> lines = new ArrayList<>();
        lines.add("EMAIL (log provider - not actually sent)");
        lines.add("");
        lines.add("To:       " + message.to());
        lines.add("Reply-To: " + (StringUtils.hasText(message.replyTo()) ? message.replyTo() : "(none)"));
        lines.add("From:     " + fromName);
        lines.add("Subject:  " + message.subject());
        lines.add("");
        // The body is multi-line; add each line so the box frames the whole message.
        message.body().lines().forEach(lines::add);

        log.info("{}", box(lines));
    }

    /**
     * Frames the given lines in a rectangle drawn with ASCII {@code + - |}, like
     * {@code LogSmsSender}'s banner. ASCII on purpose so it renders correctly in the
     * Windows/PowerShell console, where Unicode box-drawing characters often appear garbled. Lines
     * are left-aligned with a 3-space margin and right-padded to a common width so the closing
     * border lines up.
     */
    private String box(List<String> lines) {
        int padding = 3;
        int width = lines.stream().mapToInt(String::length).max().orElse(0);
        int inner = width + padding * 2;
        String nl = System.lineSeparator();
        String border = "+" + "-".repeat(inner) + "+";
        String blank = "|" + " ".repeat(inner) + "|";

        StringBuilder sb = new StringBuilder(nl).append(border).append(nl).append(blank);
        for (String line : lines) {
            sb.append(nl).append("|")
                    .append(" ".repeat(padding)).append(line)
                    .append(" ".repeat(inner - padding - line.length()))
                    .append("|");
        }
        return sb.append(nl).append(blank).append(nl).append(border).toString();
    }
}
