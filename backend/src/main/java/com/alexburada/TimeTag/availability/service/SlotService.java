package com.alexburada.TimeTag.availability.service;

import com.alexburada.TimeTag.availability.dto.AvailableSlotsResponse;

import java.time.LocalDate;
import java.util.UUID;

public interface SlotService {

    /**
     * Bookable start times for a service on a date. If {@code employeeId} is null, returns slots for
     * every employee qualified to perform the service; otherwise just that (qualified) employee.
     */
    AvailableSlotsResponse getAvailableSlots(UUID serviceId, UUID employeeId, LocalDate date);
}
