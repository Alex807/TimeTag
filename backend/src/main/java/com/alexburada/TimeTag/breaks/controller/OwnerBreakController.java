package com.alexburada.TimeTag.breaks.controller;

import com.alexburada.TimeTag.breaks.dto.BreakResponse;
import com.alexburada.TimeTag.breaks.service.BreakService;
import com.alexburada.TimeTag.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Owner read-only view of an employee's breaks, to overlay on the owner calendar. The owner can see the
 * blocked time but not change it — employees manage their own breaks via {@code /employees/me/breaks}.
 * Distinct from that self path: {@code {employeeId}} is a UUID, so it never collides with the {@code me}
 * mapping.
 */
@RestController
@RequiredArgsConstructor
public class OwnerBreakController {

    private final BreakService breakService;

    /** GET /api/v1/employees/{employeeId}/breaks?weekStart=YYYY-MM-DD — owner-only (ownership in service). */
    @GetMapping("/api/v1/employees/{employeeId}/breaks")
    public ResponseEntity<List<BreakResponse>> getEmployeeBreaks(
            @PathVariable UUID employeeId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart,
            @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(breakService.getEmployeeBreaksForOwner(employeeId, user.email(), weekStart));
    }
}
