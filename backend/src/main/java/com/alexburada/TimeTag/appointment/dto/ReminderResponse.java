package com.alexburada.TimeTag.appointment.dto;

import java.time.Instant;

/**
 * Result of sending an appointment reminder: the moment it was sent (also stored on the
 * appointment as {@code reminderSentAt}).
 */
public record ReminderResponse(Instant sentAt) {
}
