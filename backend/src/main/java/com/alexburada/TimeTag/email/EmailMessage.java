package com.alexburada.TimeTag.email;

/**
 * One outgoing email. Bodies are plain text.
 *
 * <p>{@code replyTo} and {@code fromName} are optional (nullable): when set, the recipient sees
 * {@code fromName} as the sender and replies go to {@code replyTo}, while the actual From address
 * stays the configured account. This is how a reminder can present the employee's identity without
 * spoofing their mailbox.
 */
public record EmailMessage(String to, String subject, String body, String replyTo, String fromName) {
}
