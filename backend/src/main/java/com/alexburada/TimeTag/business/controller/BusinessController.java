package com.alexburada.TimeTag.business.controller;

import com.alexburada.TimeTag.business.dto.BusinessRegistrationRequest;
import com.alexburada.TimeTag.business.dto.BusinessResponse;
import com.alexburada.TimeTag.business.dto.BusinessSummaryResponse;
import com.alexburada.TimeTag.business.dto.BusinessUpdateRequest;
import com.alexburada.TimeTag.business.service.BusinessService;
import com.alexburada.TimeTag.security.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/business")
@AllArgsConstructor
public class BusinessController {

    private BusinessService businessService;

    /**
     * POST /api/v1/business
     * Register a new business owned by the authenticated caller.
     *
     * @param user    verified caller identity (becomes the business owner)
     * @param request validated registration payload
     * @return 201 Created with the persisted business representation
     */
    @PostMapping
    public ResponseEntity<BusinessResponse> registerBusiness(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody BusinessRegistrationRequest request
    ) {
        BusinessResponse response = businessService.registerBusiness(request, user.email());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * GET /api/v1/business
     * List all businesses registered by the authenticated caller.
     *
     * @param user verified caller identity
     * @return 200 OK with a list of businesses (can be empty)
     */
    @GetMapping
    public ResponseEntity<List<BusinessResponse>> getBusinessesByOwner(
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        List<BusinessResponse> businesses = businessService.getBusinessesByOwner(user.email());
        return ResponseEntity.ok(businesses);
    }

    /**
     * GET /api/v1/business/{id}
     * Public-facing business profile for clients (no ownership check).
     */
    @GetMapping("/{id}")
    public ResponseEntity<BusinessSummaryResponse> getBusiness(@PathVariable UUID id) {
        return ResponseEntity.ok(businessService.getBusinessSummary(id));
    }

    /**
     * PUT /api/v1/business/{id}
     * Update an existing business. Only the owner can update their business.
     *
     * @param id      UUID of the business to update
     * @param user    verified caller identity (must match the business owner)
     * @param request validated update payload
     * @return 200 OK with the updated business representation
     */
    @PutMapping("/{id}")
    public ResponseEntity<BusinessResponse> updateBusiness(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody BusinessUpdateRequest request
    ) {
        BusinessResponse response = businessService.updateBusiness(id, user.email(), request);
        return ResponseEntity.ok(response);
    }

    /**
     * DELETE /api/v1/business/{id}
     * Delete an existing business. Only the owner can delete their business.
     *
     * @param id   UUID of the business to delete
     * @param user verified caller identity (must match the business owner)
     * @return 204 No Content on success
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBusiness(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        businessService.deleteBusiness(id, user.email());
        return ResponseEntity.noContent().build();
    }
}
