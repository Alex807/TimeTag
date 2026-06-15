package com.alexburada.TimeTag.account.service;

import com.alexburada.TimeTag.account.dto.AccountResponse;

public interface AccountService {

    /**
     * Finds or creates the account for the given login email, refreshes its role,
     * and returns its role and phone-verification state.
     */
    AccountResponse resolveAccount(String email);
}
