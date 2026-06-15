package com.alexburada.TimeTag.phoneverification.controller;

import com.alexburada.TimeTag.phoneverification.dto.ConfirmPhoneCodeRequest;
import com.alexburada.TimeTag.phoneverification.dto.PhoneVerificationResponse;
import com.alexburada.TimeTag.phoneverification.dto.SetPhoneNumberRequest;
import com.alexburada.TimeTag.phoneverification.service.PhoneVerificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/accounts/{accountId}/phone/verification")
public class PhoneVerificationController {

    private final PhoneVerificationService phoneVerificationService;

    /**
     * POST /api/v1/accounts/{accountId}/phone/verification
     * Sets/updates the account's phone number and sends a verification code.
     *
     * @return 200 OK with the masked number and the code's expiry time
     */
    @PostMapping
    public ResponseEntity<PhoneVerificationResponse> requestCode(
            @PathVariable UUID accountId,
            @Valid @RequestBody SetPhoneNumberRequest request
    ) {
        return ResponseEntity.ok(
                phoneVerificationService.requestCode(accountId, request.phoneNumber()));
    }

    /**
     * POST /api/v1/accounts/{accountId}/phone/verification/confirm
     * Confirms a previously sent code and, on success, marks the number verified.
     *
     * @return 200 OK with the verified status
     */
    @PostMapping("/confirm")
    public ResponseEntity<PhoneVerificationResponse> confirmCode(
            @PathVariable UUID accountId,
            @Valid @RequestBody ConfirmPhoneCodeRequest request
    ) {
        return ResponseEntity.ok(
                phoneVerificationService.confirmCode(accountId, request.code()));
    }
}
