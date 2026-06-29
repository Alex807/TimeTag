package com.alexburada.TimeTag.account.controller;

import com.alexburada.TimeTag.account.dto.AccountResponse;
import com.alexburada.TimeTag.account.dto.ResolveAccountRequest;
import com.alexburada.TimeTag.account.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/accounts")
public class AccountController {

    private final AccountService accountService;

    /**
     * POST /api/v1/accounts/resolve
     * Called right after Google login. Find-or-creates the account for the email
     * and returns its role + phone-verification state so the client knows whether
     * to prompt for phone verification.
     *
     * @return 200 OK with the resolved account
     */
    @PostMapping("/resolve")
    public ResponseEntity<AccountResponse> resolve(@Valid @RequestBody ResolveAccountRequest request) {
        return ResponseEntity.ok(accountService.resolveAccount(
                request.email(), request.firstName(), request.lastName(), request.picture()));
    }
}
