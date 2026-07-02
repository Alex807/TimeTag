package com.alexburada.TimeTag.employee.dto;

/**
 * Reminder config the employee dashboard mirrors so its UI matches the backend — currently just the
 * manual resend cooldown, so the countdown on the button lines up with the server-side guard.
 */
public record ReminderSettingsResponse(int cooldownMinutes) {
}
