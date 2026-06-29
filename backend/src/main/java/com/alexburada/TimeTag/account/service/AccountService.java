package com.alexburada.TimeTag.account.service;

import com.alexburada.TimeTag.account.dto.AccountProfileResponse;
import com.alexburada.TimeTag.account.dto.AccountResponse;
import com.alexburada.TimeTag.account.dto.UpdateProfileRequest;

public interface AccountService {

    /**
     * Finds or creates the account for the login email, refreshes its role, and (on first login / when
     * still empty) seeds the display name and avatar from the Google token. Returns role + phone state
     * + display fields.
     */
    AccountResponse resolveAccount(String email, String firstName, String lastName, String picture);

    /** The caller's own full profile. */
    AccountProfileResponse getProfile(String email);

    /** Updates the caller's first/last name and description. */
    AccountProfileResponse updateProfile(String email, UpdateProfileRequest request);

    /** Sets the caller's avatar URL (after a Cloudinary upload). */
    AccountProfileResponse setAvatar(String email, String imageUrl);

    /** Clears the caller's avatar so the initials placeholder is shown. */
    AccountProfileResponse removeAvatar(String email);
}
