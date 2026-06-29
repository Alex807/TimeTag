package com.alexburada.TimeTag.offering.controller;

import com.alexburada.TimeTag.offering.dto.BusinessSearchResultResponse;
import com.alexburada.TimeTag.offering.dto.CategoryResponse;
import com.alexburada.TimeTag.offering.dto.ProfessionalResponse;
import com.alexburada.TimeTag.offering.dto.ServiceResponse;
import com.alexburada.TimeTag.offering.enums.ServiceCategory;
import com.alexburada.TimeTag.offering.service.OfferingService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

/**
 * Client-facing read endpoints for discovering and booking. These are public (no authentication)
 * so anonymous visitors can search and browse; see {@code SecurityConfig}. Owner-only catalog
 * management stays in {@code ServiceController}.
 */
@RestController
@RequiredArgsConstructor
public class CatalogController {

    private final OfferingService offeringService;

    /**
     * GET /api/v1/search/services?q=&category=&location=&date=&from=&to=
     * Businesses offering active services that match the text, category and city, optionally
     * restricted to those open in a date + time window (working-hours overlap). Omitting the time
     * params (or sending {@code date} only) means "any time".
     */
    @GetMapping("/api/v1/search/services")
    public ResponseEntity<List<BusinessSearchResultResponse>> searchServices(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) ServiceCategory category,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime to
    ) {
        return ResponseEntity.ok(offeringService.searchServices(q, category, location, date, from, to));
    }

    /**
     * GET /api/v1/categories
     * The selectable service categories (value + display label) for the search bar.
     */
    @GetMapping("/api/v1/categories")
    public ResponseEntity<List<CategoryResponse>> getCategories() {
        return ResponseEntity.ok(offeringService.getCategories());
    }

    /**
     * GET /api/v1/services/suggestions?q=&category=
     * Live name suggestions for the search bar: distinct active service names matching the prefix,
     * optionally narrowed to a category.
     */
    @GetMapping("/api/v1/services/suggestions")
    public ResponseEntity<List<String>> suggestServiceNames(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) ServiceCategory category
    ) {
        return ResponseEntity.ok(offeringService.suggestServiceNames(q, category));
    }

    /**
     * GET /api/v1/businesses/{businessId}/services
     * The active services a business offers (for the booking wizard).
     */
    @GetMapping("/api/v1/businesses/{businessId}/services")
    public ResponseEntity<List<ServiceResponse>> getBusinessServices(@PathVariable UUID businessId) {
        return ResponseEntity.ok(offeringService.getActiveServicesForBusiness(businessId));
    }

    /**
     * GET /api/v1/services/{serviceId}/professionals
     * The employees who can perform a service (for the "Select professional" step).
     */
    @GetMapping("/api/v1/services/{serviceId}/professionals")
    public ResponseEntity<List<ProfessionalResponse>> getProfessionals(@PathVariable UUID serviceId) {
        return ResponseEntity.ok(offeringService.getProfessionalsForService(serviceId));
    }
}
