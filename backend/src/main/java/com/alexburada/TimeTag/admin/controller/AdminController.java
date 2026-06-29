package com.alexburada.TimeTag.admin.controller;

import com.alexburada.TimeTag.admin.service.AdminService;
import com.alexburada.TimeTag.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    /**
     * DELETE /api/v1/admin/system-data — wipe all application data so the app can start fresh.
     * Admin-only: the caller's identity comes from the verified Google token, and the service
     * authorizes it against the admin email allowlist (403 if not an admin).
     */
    @DeleteMapping("/system-data")
    public ResponseEntity<Void> deleteSystemData(@AuthenticationPrincipal AuthenticatedUser user) {
        adminService.deleteAllData(user.email());
        return ResponseEntity.noContent().build();
    }
}
