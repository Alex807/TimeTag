package com.alexburada.TimeTag.registration.controller;

import com.alexburada.TimeTag.registration.dto.CreateRegistrationTokenRequest;
import com.alexburada.TimeTag.registration.dto.RegistrationTokenResponse;
import com.alexburada.TimeTag.registration.service.RegistrationTokenService;
import com.alexburada.TimeTag.security.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/registration-tokens")
@RequiredArgsConstructor
public class RegistrationTokenController {

    private final RegistrationTokenService registrationTokenService;

    /**
     * POST /api/v1/registration-tokens
     * Owner creates a new registration link with a usage limit. The shareable token value is
     * returned in the response (only ever exposed to the owner that created it).
     *
     * @param user    verified caller identity (must own the target business)
     * @param request businessId, maxUses
     * @return 201 Created with the token details including the token value to share
     */
    @PostMapping
    public ResponseEntity<RegistrationTokenResponse> createToken(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody CreateRegistrationTokenRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(registrationTokenService.createToken(request, user.email()));
    }

    /**
     * DELETE /api/v1/registration-tokens/{tokenId}
     * Owner deactivates a registration link so it can no longer be used.
     *
     * @param tokenId UUID of the token
     * @param user    verified caller identity (must own the token's business)
     * @return 204 No Content
     */
    @DeleteMapping("/{tokenId}")
    public ResponseEntity<Void> deactivateToken(
            @PathVariable UUID tokenId,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        registrationTokenService.deactivateToken(tokenId, user.email());
        return ResponseEntity.noContent().build();
    }
}
