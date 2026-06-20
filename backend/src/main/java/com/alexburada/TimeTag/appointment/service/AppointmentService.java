package com.alexburada.TimeTag.appointment.service;

import com.alexburada.TimeTag.appointment.dto.AppointmentResponse;
import com.alexburada.TimeTag.appointment.dto.CreateAppointmentRequest;
import com.alexburada.TimeTag.appointment.dto.OwnerAppointmentResponse;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface AppointmentService {

    AppointmentResponse createAppointment(CreateAppointmentRequest request, String clientEmail, String clientName);

    List<AppointmentResponse> getMyAppointments(String clientEmail);

    void cancelAppointment(UUID appointmentId, String clientEmail);

    /** Owner calendar: an employee's confirmed appointments for the week starting {@code weekStart}. */
    List<OwnerAppointmentResponse> getEmployeeCalendar(UUID employeeId, String ownerEmail, LocalDate weekStart);
}
