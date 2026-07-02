package com.alexburada.TimeTag.employee.service;

import com.alexburada.TimeTag.appointment.dto.OwnerAppointmentResponse;
import com.alexburada.TimeTag.appointment.dto.ReminderResponse;
import com.alexburada.TimeTag.availability.dto.WorkingHoursResponse;
import com.alexburada.TimeTag.breaks.dto.BreakResponse;
import com.alexburada.TimeTag.breaks.dto.CreateBreakRequest;
import com.alexburada.TimeTag.employee.dto.EmployeeMembershipResponse;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * The signed-in employee's own dashboard surface. Every method is scoped to "me": the caller is the
 * verified email, and every {@code employeeId} is checked to be one of the caller's own active employee
 * records before any data is read or written.
 */
public interface EmployeeSelfService {

    /** Every active business the caller works at (drives the dashboard's business switcher). */
    List<EmployeeMembershipResponse> getMyMemberships(String email);

    /** The caller's read-only weekly working hours at the chosen business (the owner sets these). */
    List<WorkingHoursResponse> getMyWorkingHours(String email, UUID employeeId);

    /** The caller's confirmed appointments for the week starting {@code weekStart} (a Monday). */
    List<OwnerAppointmentResponse> getMyAppointments(String email, UUID employeeId, LocalDate weekStart);

    /** Emails the client of {@code appointmentId} a reminder; the appointment must belong to the caller. */
    ReminderResponse sendAppointmentReminder(String email, UUID employeeId, UUID appointmentId);

    /** The caller's break blocks overlapping the week starting {@code weekStart}. */
    List<BreakResponse> getMyBreaks(String email, UUID employeeId, LocalDate weekStart);

    /** Adds a break to the caller's own calendar. */
    BreakResponse createMyBreak(String email, UUID employeeId, CreateBreakRequest request);

    /** Removes one of the caller's own breaks. */
    void deleteMyBreak(String email, UUID employeeId, UUID breakId);
}
