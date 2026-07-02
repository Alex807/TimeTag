package com.alexburada.TimeTag.appointment.service;

import com.alexburada.TimeTag.appointment.dto.ReminderResponse;

import java.util.UUID;

/**
 * Sends an email reminder to the client of a specific appointment. The caller is responsible for
 * checking the employee identity; this service enforces the appointment-side rules (it must belong
 * to {@code employeeId}, be CONFIRMED and still upcoming) and records when the reminder was sent.
 */
public interface AppointmentReminderService {

    /**
     * Emails the client a reminder for {@code appointmentId} and stamps it as reminded.
     *
     * @param employeeId    the employee the appointment must belong to (already verified as the caller)
     * @param appointmentId the appointment to remind about
     * @return when the reminder was sent
     */
    ReminderResponse sendReminder(UUID employeeId, UUID appointmentId);
}
