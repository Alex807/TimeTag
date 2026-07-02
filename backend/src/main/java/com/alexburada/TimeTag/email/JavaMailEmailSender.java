package com.alexburada.TimeTag.email;

import com.alexburada.TimeTag.exception.EmailDeliveryException;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;

/**
 * Real email delivery via {@link JavaMailSender} (SMTP configured under {@code spring.mail.*}).
 * Active only when {@code timetag.email.provider=smtp}; otherwise {@link LogEmailSender} is used
 * and this class is never instantiated. Mirrors
 * {@link com.alexburada.TimeTag.phoneverification.sms.TwilioSmsSender}.
 *
 * <p>The From address is the authenticated mail account ({@code spring.mail.username}) — Gmail
 * rewrites anything else anyway — so the employee's identity travels in the From display name and
 * the Reply-To. Built with {@link MimeMessageHelper} in UTF-8 so Romanian display names and bodies
 * encode correctly.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "timetag.email.provider", havingValue = "smtp")
public class JavaMailEmailSender implements EmailSender {

    private final JavaMailSender mailSender;
    private final EmailProperties emailProperties;
    /** The account we authenticate as; for Gmail the visible From must equal it. */
    private final String fromAddress;

    public JavaMailEmailSender(JavaMailSender mailSender, EmailProperties emailProperties,
                               @Value("${spring.mail.username}") String fromAddress) {
        this.mailSender = mailSender;
        this.emailProperties = emailProperties;
        this.fromAddress = fromAddress;
    }

    @Override
    public void send(EmailMessage message) {
        try {
            MimeMessage mime = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mime, StandardCharsets.UTF_8.name());

            String displayName = StringUtils.hasText(message.fromName())
                    ? message.fromName()
                    : emailProperties.getFromName();
            helper.setFrom(fromAddress, displayName);
            helper.setTo(message.to());
            helper.setSubject(message.subject());
            helper.setText(message.body(), false); // false = plain text, not HTML
            if (StringUtils.hasText(message.replyTo())) {
                helper.setReplyTo(message.replyTo());
            }

            mailSender.send(mime);
        } catch (MessagingException | UnsupportedEncodingException | MailException ex) {
            // Log the real cause for the developer; return a generic message to the caller.
            log.error("Email delivery failed for {}: {}", message.to(), ex.getMessage());
            throw new EmailDeliveryException("Could not send the email. Please try again later.");
        }
    }
}
