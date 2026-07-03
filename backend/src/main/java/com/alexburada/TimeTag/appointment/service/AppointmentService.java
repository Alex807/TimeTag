package com.alexburada.TimeTag.appointment.service;

import com.alexburada.TimeTag.appointment.dto.AppointmentResponse;
import com.alexburada.TimeTag.appointment.dto.CreateAppointmentRequest;
import com.alexburada.TimeTag.appointment.dto.OwnerAppointmentResponse;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface AppointmentService {

    AppointmentResponse createAppointment(CreateAppointmentRequest request, String clientEmail, String clientName);

    List<AppointmentResponse> getMyAppointments(String clientEmail);

    /** One of the client's own appointments, by id (for the detail page). 403 if it isn't theirs. */
    AppointmentResponse getMyAppointment(UUID appointmentId, String clientEmail);

    void cancelAppointment(UUID appointmentId, String clientEmail);

    /** Owner calendar: an employee's confirmed appointments for the week starting {@code weekStart}. */
    List<OwnerAppointmentResponse> getEmployeeCalendar(UUID employeeId, String ownerEmail, LocalDate weekStart);

    /** Client reschedules their own CONFIRMED appointment to a new start time (same service + employee). */
    AppointmentResponse rescheduleAppointment(UUID appointmentId, Instant newStartTime, String clientEmail);

    /** Owner reschedules a CONFIRMED appointment in a business they own to a new start time. */
    AppointmentResponse rescheduleAppointmentAsOwner(UUID appointmentId, Instant newStartTime, String ownerEmail);
}
