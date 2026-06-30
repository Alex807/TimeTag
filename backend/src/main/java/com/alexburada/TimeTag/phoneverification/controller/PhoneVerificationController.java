package com.alexburada.TimeTag.phoneverification.controller;

import com.alexburada.TimeTag.phoneverification.dto.ConfirmPhoneCodeRequest;
import com.alexburada.TimeTag.phoneverification.dto.PhoneVerificationResponse;
import com.alexburada.TimeTag.phoneverification.dto.SetPhoneNumberRequest;
import com.alexburada.TimeTag.phoneverification.service.PhoneVerificationService;
import com.alexburada.TimeTag.security.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * Phone verification for the signed-in user's own account. Every endpoint operates on "me" — the caller
 * derived from the verified Google token — so a user can only ever set/verify their own phone number.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/accounts/me/phone/verification")
public class PhoneVerificationController {

    private final PhoneVerificationService phoneVerificationService;

    /**
     * POST /api/v1/accounts/me/phone/verification
     * Sets/updates the caller's phone number and sends a verification code.
     *
     * @return 200 OK with the masked number and the code's expiry time
     */
    @PostMapping
    public ResponseEntity<PhoneVerificationResponse> requestCode(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody SetPhoneNumberRequest request) {
        return ResponseEntity.ok(
                phoneVerificationService.requestCode(user.email(), request.phoneNumber()));
    }

    /**
     * POST /api/v1/accounts/me/phone/verification/confirm
     * Confirms a previously sent code and, on success, marks the caller's number verified.
     *
     * @return 200 OK with the verified status
     */
    @PostMapping("/confirm")
    public ResponseEntity<PhoneVerificationResponse> confirmCode(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody ConfirmPhoneCodeRequest request) {
        return ResponseEntity.ok(
                phoneVerificationService.confirmCode(user.email(), request.code()));
    }
}
