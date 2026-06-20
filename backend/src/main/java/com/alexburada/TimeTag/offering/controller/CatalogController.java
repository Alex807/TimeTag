package com.alexburada.TimeTag.offering.controller;

import com.alexburada.TimeTag.offering.dto.BusinessSearchResultResponse;
import com.alexburada.TimeTag.offering.dto.ProfessionalResponse;
import com.alexburada.TimeTag.offering.dto.ServiceResponse;
import com.alexburada.TimeTag.offering.enums.ServiceCategory;
import com.alexburada.TimeTag.offering.service.OfferingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Client-facing read endpoints for discovering and booking — no ownership checks (any
 * authenticated user). Owner-only catalog management stays in {@code ServiceController}.
 */
@RestController
@RequiredArgsConstructor
public class CatalogController {

    private final OfferingService offeringService;

    /**
     * GET /api/v1/search/services?q=&category=
     * Businesses offering active services that match the text and/or category.
     */
    @GetMapping("/api/v1/search/services")
    public ResponseEntity<List<BusinessSearchResultResponse>> searchServices(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) ServiceCategory category
    ) {
        return ResponseEntity.ok(offeringService.searchServices(q, category));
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
