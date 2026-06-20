package com.alexburada.TimeTag.availability.controller;

import com.alexburada.TimeTag.availability.dto.AvailableSlotsResponse;
import com.alexburada.TimeTag.availability.service.SlotService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/services/{serviceId}/available-slots")
@RequiredArgsConstructor
public class SlotController {

    private final SlotService slotService;

    /**
     * GET /api/v1/services/{serviceId}/available-slots?date=YYYY-MM-DD&employeeId=...
     * Bookable start times for the service on the given date (optionally narrowed to one employee).
     * Authenticated: any logged-in user (e.g. a client) may read availability.
     */
    @GetMapping
    public ResponseEntity<AvailableSlotsResponse> getAvailableSlots(
            @PathVariable UUID serviceId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) UUID employeeId
    ) {
        return ResponseEntity.ok(slotService.getAvailableSlots(serviceId, employeeId, date));
    }
}
