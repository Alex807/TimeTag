package com.alexburada.TimeTag.breaks.service;

import com.alexburada.TimeTag.breaks.dto.BreakResponse;
import com.alexburada.TimeTag.breaks.dto.CreateBreakRequest;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Manages an employee's own break blocks. The caller's employee identity is resolved and authorized by
 * the employee dashboard layer, which passes the resolved {@code employeeId} here. {@code deleteBreak}
 * re-checks the break belongs to that employee so one employee can never remove another's break.
 */
public interface BreakService {

    BreakResponse createBreak(UUID employeeId, CreateBreakRequest request);

    List<BreakResponse> getBreaks(UUID employeeId, Instant from, Instant to);

    void deleteBreak(UUID breakId, UUID employeeId);

    /**
     * Owner read-only view of an employee's breaks for the week starting {@code weekStart}. Verifies the
     * caller owns the employee's business; the owner can see the blocked time but never change it.
     */
    List<BreakResponse> getEmployeeBreaksForOwner(UUID employeeId, String ownerEmail, LocalDate weekStart);
}
