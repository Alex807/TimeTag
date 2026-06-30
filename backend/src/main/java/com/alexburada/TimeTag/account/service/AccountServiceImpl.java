package com.alexburada.TimeTag.account.service;

import com.alexburada.TimeTag.account.AccountProperties;
import com.alexburada.TimeTag.account.dto.AccountProfileResponse;
import com.alexburada.TimeTag.account.dto.AccountResponse;
import com.alexburada.TimeTag.account.dto.UpdateProfileRequest;
import com.alexburada.TimeTag.account.entity.UserAccount;
import com.alexburada.TimeTag.account.enums.UserRole;
import com.alexburada.TimeTag.account.repository.UserAccountRepository;
import com.alexburada.TimeTag.business.repository.BusinessRepository;
import com.alexburada.TimeTag.exception.AccountNotFoundException;
import com.alexburada.TimeTag.registration.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AccountServiceImpl implements AccountService {

    private final UserAccountRepository accountRepository;
    private final BusinessRepository businessRepository;
    private final EmployeeRepository employeeRepository;
    private final AccountProperties accountProperties;

    @Override
    @Transactional
    public AccountResponse resolveAccount(String email, String firstName, String lastName, String picture) {
        Optional<UserAccount> existing = accountRepository.findByEmailIgnoreCase(email);
        boolean isNew = existing.isEmpty();
        UserAccount account = existing.orElseGet(() -> UserAccount.builder()
                .email(email)
                .phoneVerified(false)
                .build());

        account.setRole(resolveRole(email));

        // Seed the display name from Google only when we don't already have one — never overwrites a
        // value the user has edited. The avatar is seeded on creation only, so a later "remove photo"
        // stays removed (we don't resurrect it from Google on the next login).
        if (isBlank(account.getFirstName()) && !isBlank(firstName)) account.setFirstName(firstName.trim());
        if (isBlank(account.getLastName()) && !isBlank(lastName)) account.setLastName(lastName.trim());
        if (isNew && !isBlank(picture)) account.setImageUrl(picture.trim());

        UserAccount saved = accountRepository.save(account);

        return new AccountResponse(
                saved.getId(), saved.getEmail(), saved.getRole(),
                saved.isPhoneVerified(), requiresPhone(saved.getRole()),
                saved.getFirstName(), saved.getLastName(), saved.getImageUrl());
    }

    @Override
    @Transactional(readOnly = true)
    public AccountProfileResponse getProfile(String email) {
        return toProfile(loadByEmail(email));
    }

    @Override
    @Transactional
    public AccountProfileResponse updateProfile(String email, UpdateProfileRequest request) {
        UserAccount account = loadByEmail(email);
        account.setFirstName(trimToNull(request.firstName()));
        account.setLastName(trimToNull(request.lastName()));
        account.setDescription(trimToNull(request.description()));
        return toProfile(accountRepository.save(account));
    }

    @Override
    @Transactional
    public AccountProfileResponse setAvatar(String email, String imageUrl) {
        UserAccount account = loadByEmail(email);
        account.setImageUrl(imageUrl);
        return toProfile(accountRepository.save(account));
    }

    @Override
    @Transactional
    public AccountProfileResponse removeAvatar(String email) {
        UserAccount account = loadByEmail(email);
        account.setImageUrl(null);
        return toProfile(accountRepository.save(account));
    }

    /**
     * Determines the role, respecting the hierarchy ADMIN &gt; OWNER &gt; EMPLOYEE &gt; CLIENT.
     *
     * <p>The configured admin allowlist is the single source of truth for ADMIN — no stickiness, so an
     * account dropped from the list is demoted to its data-derived role on its next login. Otherwise the
     * role is derived from the data: an owner of an <b>active</b> business is OWNER, an <b>active</b>
     * employee is EMPLOYEE, everyone else is CLIENT. Only active (non-soft-deleted) records count, so
     * "deleting" the last business / removing the employee demotes the account.
     */
    private UserRole resolveRole(String email) {
        if (isConfiguredAdmin(email)) {
            return UserRole.ADMIN;
        }
        if (businessRepository.existsByOwnerEmailIgnoreCaseAndActiveTrue(email)) {
            return UserRole.OWNER;
        }
        if (employeeRepository.existsByEmailIgnoreCaseAndActiveTrue(email)) {
            return UserRole.EMPLOYEE;
        }
        return UserRole.CLIENT;
    }

    private boolean isConfiguredAdmin(String email) {
        return accountProperties.getAdminEmails().stream()
                .anyMatch(allowed -> allowed.equalsIgnoreCase(email));
    }

    // Only clients and employees verify a phone; owners and admins are exempt.
    private boolean requiresPhone(UserRole role) {
        return role == UserRole.CLIENT || role == UserRole.EMPLOYEE;
    }

    private UserAccount loadByEmail(String email) {
        return accountRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new AccountNotFoundException("Account for '" + email + "' was not found."));
    }

    private AccountProfileResponse toProfile(UserAccount a) {
        return new AccountProfileResponse(
                a.getId(), a.getEmail(), a.getRole(),
                a.getFirstName(), a.getLastName(), a.getImageUrl(), a.getDescription(),
                a.getPhoneNumber(), a.isPhoneVerified());
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private static String trimToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
