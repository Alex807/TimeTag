package com.alexburada.TimeTag.availability.service;

import com.alexburada.TimeTag.availability.dto.AvailableSlotsResponse;

import java.time.LocalDate;
import java.util.UUID;

public interface SlotService {

    /**
     * Bookable start times for a service on a date. If {@code employeeId} is null, returns slots for
     * every employee qualified to perform the service; otherwise just that (qualified) employee.
     * When {@code clientEmail} is given, slots overlapping that client's own CONFIRMED appointments
     * (at any business) are also dropped, so a client is never offered a time they're already booked.
     * Pass {@code null} to skip that personal filter (e.g. anonymous view, or booking validation).
     * {@code granularityMinutes} sets the spacing between offered start times (15, 30 or 60; any other
     * value falls back to 15) — a coarser grid simply thins the list.
     */
    AvailableSlotsResponse getAvailableSlots(UUID serviceId, UUID employeeId, LocalDate date, String clientEmail,
                                             int granularityMinutes);

    /**
     * As {@link #getAvailableSlots(UUID, UUID, LocalDate, String, int)}, but excludes one appointment
     * from the employee's conflict set. Used when validating a reschedule so the appointment being
     * moved does not block its own new time. Pass {@code null} to exclude nothing.
     */
    AvailableSlotsResponse getAvailableSlots(UUID serviceId, UUID employeeId, LocalDate date, String clientEmail,
                                             int granularityMinutes, UUID excludeAppointmentId);
}
