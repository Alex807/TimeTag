package com.alexburada.TimeTag.account.controller;

import com.alexburada.TimeTag.account.dto.AccountResponse;
import com.alexburada.TimeTag.account.dto.ResolveAccountRequest;
import com.alexburada.TimeTag.account.service.AccountService;
import com.alexburada.TimeTag.security.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/accounts")
public class AccountController {

    private final AccountService accountService;

    /**
     * POST /api/v1/accounts/resolve
     * Called right after Google login. Find-or-creates the caller's account — identity (email) comes
     * from the verified Google token, not the body — and returns its role + phone-verification state so
     * the client knows whether to prompt for phone verification. The body carries only optional display
     * seeds (name/picture).
     *
     * @return 200 OK with the resolved account
     */
    @PostMapping("/resolve")
    public ResponseEntity<AccountResponse> resolve(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody ResolveAccountRequest request) {
        return ResponseEntity.ok(accountService.resolveAccount(
                user.email(), request.firstName(), request.lastName(), request.picture()));
    }
}
