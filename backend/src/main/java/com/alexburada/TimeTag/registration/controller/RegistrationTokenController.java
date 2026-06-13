package com.alexburada.TimeTag.registration.controller;

import com.alexburada.TimeTag.registration.dto.CreateRegistrationTokenRequest;
import com.alexburada.TimeTag.registration.dto.RegistrationTokenResponse;
import com.alexburada.TimeTag.registration.service.RegistrationTokenService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/registration-tokens")
@RequiredArgsConstructor
public class RegistrationTokenController {

    private final RegistrationTokenService registrationTokenService;

    /**
     * POST /api/v1/registration-tokens
     * Owner creates a new registration link with a usage limit.
     *
     * @param request businessId, ownerEmail, maxUses
     * @return 201 Created with the token details including the token value to share
     */
    @PostMapping
    public ResponseEntity<RegistrationTokenResponse> createToken(
            @Valid @RequestBody CreateRegistrationTokenRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(registrationTokenService.createToken(request));
    }

    /**
     * GET /api/v1/registration-tokens/{tokenId}
     * Retrieve details of a registration token by its UUID.
     *
     * @param tokenId UUID of the token
     * @return 200 OK with token details
     */
    @GetMapping("/{tokenId}")
    public ResponseEntity<RegistrationTokenResponse> getToken(
            @PathVariable UUID tokenId
    ) {
        return ResponseEntity.ok(registrationTokenService.getToken(tokenId));
    }

    /**
     * DELETE /api/v1/registration-tokens/{tokenId}?requesterEmail=...
     * Owner deactivates a registration link so it can no longer be used.
     *
     * @param tokenId        UUID of the token
     * @param requesterEmail owner's email (must match business owner)
     * @return 204 No Content
     */
    @DeleteMapping("/{tokenId}")
    public ResponseEntity<Void> deactivateToken(
            @PathVariable UUID tokenId,
            @RequestParam String requesterEmail
    ) {
        registrationTokenService.deactivateToken(tokenId, requesterEmail);
        return ResponseEntity.noContent().build();
    }
}

