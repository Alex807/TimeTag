package com.alexburada.TimeTag.account.service;

import com.alexburada.TimeTag.account.AccountProperties;
import com.alexburada.TimeTag.account.dto.AccountResponse;
import com.alexburada.TimeTag.account.entity.UserAccount;
import com.alexburada.TimeTag.account.enums.UserRole;
import com.alexburada.TimeTag.account.repository.UserAccountRepository;
import com.alexburada.TimeTag.business.repository.BusinessRepository;
import com.alexburada.TimeTag.registration.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AccountServiceImpl implements AccountService {

    private final UserAccountRepository accountRepository;
    private final BusinessRepository businessRepository;
    private final EmployeeRepository employeeRepository;
    private final AccountProperties accountProperties;

    @Override
    @Transactional
    public AccountResponse resolveAccount(String email) {
        UserAccount account = accountRepository.findByEmailIgnoreCase(email)
                .orElseGet(() -> UserAccount.builder()
                        .email(email)
                        .phoneVerified(false)
                        .build());

        account.setRole(resolveRole(email, account.getRole()));
        UserAccount saved = accountRepository.save(account);

        return new AccountResponse(
                saved.getId(), saved.getEmail(), saved.getRole(),
                saved.isPhoneVerified(), requiresPhone(saved.getRole()));
    }

    /**
     * Determines the role, respecting the hierarchy ADMIN &gt; OWNER &gt; EMPLOYEE
     * &gt; CLIENT.
     *
     * <p>ADMIN is <b>sticky</b>: once an account is ADMIN, a later login never
     * demotes it. New/non-admin accounts are (re)assigned: configured admin
     * emails become ADMIN, then business owners are OWNER, existing employees are
     * EMPLOYEE, and everyone else is CLIENT. The refresh lets a client who later
     * registers a business become an owner; phone state is left untouched.
     */
    private UserRole resolveRole(String email, UserRole currentRole) {
        if (currentRole == UserRole.ADMIN) {
            return UserRole.ADMIN;
        }
        if (isConfiguredAdmin(email)) {
            return UserRole.ADMIN;
        }
        if (businessRepository.existsByOwnerEmailIgnoreCase(email)) {
            return UserRole.OWNER;
        }
        if (employeeRepository.existsByEmailIgnoreCase(email)) {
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
}
