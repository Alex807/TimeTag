package com.alexburada.TimeTag.business.controller;

import com.alexburada.TimeTag.business.dto.BusinessRegistrationRequest;
import com.alexburada.TimeTag.business.dto.BusinessResponse;
import com.alexburada.TimeTag.business.dto.BusinessUpdateRequest;
import com.alexburada.TimeTag.business.service.BusinessService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
     * Register a new business.
     *
     * @param request validated registration payload
     * @return 201 Created with the persisted business representation
     */
    @PostMapping
    public ResponseEntity<BusinessResponse> registerBusiness(
            @Valid @RequestBody BusinessRegistrationRequest request
    ) {
        BusinessResponse response = businessService.registerBusiness(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * GET /api/v1/business?ownerEmail=...
     * List all businesses registered by the given owner email.
     *
     * @param ownerEmail the Google account email of the owner
     * @return 200 OK with a list of businesses (can be empty)
     */
    @GetMapping
    public ResponseEntity<List<BusinessResponse>> getBusinessesByOwner(
            @RequestParam String ownerEmail
    ) {
        List<BusinessResponse> businesses = businessService.getBusinessesByOwner(ownerEmail);
        return ResponseEntity.ok(businesses);
    }

    /**
     * PUT /api/v1/business/{id}?requesterEmail=...
     * Update an existing business. Only the owner can update their business.
     *
     * @param id             UUID of the business to update
     * @param requesterEmail Google account email of the requester (must match ownerEmail)
     * @param request        validated update payload
     * @return 200 OK with the updated business representation
     */
    @PutMapping("/{id}")
    public ResponseEntity<BusinessResponse> updateBusiness( //adauga si auth prin JWT
            @PathVariable UUID id,
            @RequestParam String requesterEmail,
            @Valid @RequestBody BusinessUpdateRequest request
    ) {
        BusinessResponse response = businessService.updateBusiness(id, requesterEmail, request);
        return ResponseEntity.ok(response);
    }

    /**
     * DELETE /api/v1/business/{id}?requesterEmail=...
     * Delete an existing business. Only the owner can delete their business.
     *
     * @param id             UUID of the business to delete
     * @param requesterEmail Google account email of the requester (must match ownerEmail)
     * @return 204 No Content on success
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBusiness(
            @PathVariable UUID id,
            @RequestParam String requesterEmail
    ) {
        businessService.deleteBusiness(id, requesterEmail);
        return ResponseEntity.noContent().build();
    }
}
