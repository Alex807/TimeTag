package com.alexburada.TimeTag.account.controller;

import com.alexburada.TimeTag.account.dto.AccountProfileResponse;
import com.alexburada.TimeTag.account.dto.UpdateProfileRequest;
import com.alexburada.TimeTag.account.service.AccountService;
import com.alexburada.TimeTag.cloudinary.CloudinaryService;
import com.alexburada.TimeTag.security.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * The signed-in user's own profile. Every endpoint operates on "me" — the caller derived from the
 * verified Google token — so a user can only ever read or edit their own account.
 */
@RestController
@RequestMapping("/api/v1/accounts/me")
@RequiredArgsConstructor
public class ProfileController {

    private final AccountService accountService;
    private final CloudinaryService cloudinaryService;

    @GetMapping
    public ResponseEntity<AccountProfileResponse> getProfile(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(accountService.getProfile(user.email()));
    }

    @PatchMapping
    public ResponseEntity<AccountProfileResponse> updateProfile(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(accountService.updateProfile(user.email(), request));
    }

    @PostMapping("/avatar")
    public ResponseEntity<AccountProfileResponse> uploadAvatar(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam("file") MultipartFile file) {
        String url = cloudinaryService.uploadProfileImage(file);
        return ResponseEntity.ok(accountService.setAvatar(user.email(), url));
    }

    @DeleteMapping("/avatar")
    public ResponseEntity<AccountProfileResponse> removeAvatar(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(accountService.removeAvatar(user.email()));
    }
}
