package com.alexburada.TimeTag.account;

import com.alexburada.TimeTag.account.dto.AccountResponse;
import com.alexburada.TimeTag.account.entity.UserAccount;
import com.alexburada.TimeTag.account.enums.UserRole;
import com.alexburada.TimeTag.account.repository.UserAccountRepository;
import com.alexburada.TimeTag.account.service.AccountServiceImpl;
import com.alexburada.TimeTag.business.repository.BusinessRepository;
import com.alexburada.TimeTag.registration.repository.EmployeeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private UserAccountRepository accountRepository;
    @Mock
    private BusinessRepository businessRepository;
    @Mock
    private EmployeeRepository employeeRepository;

    // Real properties so admin-allowlist behaviour can be exercised directly.
    private final AccountProperties accountProperties = new AccountProperties();

    private AccountServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AccountServiceImpl(
                accountRepository, businessRepository, employeeRepository, accountProperties);
        when(accountRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void resolve_ownerEmail_isOwnerAndPhoneNotRequired() {
        when(businessRepository.existsByOwnerEmailIgnoreCaseAndActiveTrue("owner@example.com")).thenReturn(true);
        when(accountRepository.findByEmailIgnoreCase("owner@example.com")).thenReturn(Optional.empty());

        AccountResponse response = service.resolveAccount("owner@example.com", null, null, null);

        assertThat(response.role()).isEqualTo(UserRole.OWNER);
        assertThat(response.phoneRequired()).isFalse();
    }

    @Test
    void resolve_unknownEmail_isClientAndPhoneRequired() {
        when(businessRepository.existsByOwnerEmailIgnoreCaseAndActiveTrue("client@example.com")).thenReturn(false);
        when(employeeRepository.existsByEmailIgnoreCaseAndActiveTrue("client@example.com")).thenReturn(false);
        when(accountRepository.findByEmailIgnoreCase("client@example.com")).thenReturn(Optional.empty());

        AccountResponse response = service.resolveAccount("client@example.com", null, null, null);

        assertThat(response.role()).isEqualTo(UserRole.CLIENT);
        assertThat(response.phoneRequired()).isTrue();
    }

    @Test
    void resolve_employeeEmail_isEmployeeAndPhoneRequired() {
        when(businessRepository.existsByOwnerEmailIgnoreCaseAndActiveTrue("emp@example.com")).thenReturn(false);
        when(employeeRepository.existsByEmailIgnoreCaseAndActiveTrue("emp@example.com")).thenReturn(true);
        when(accountRepository.findByEmailIgnoreCase("emp@example.com")).thenReturn(Optional.empty());

        AccountResponse response = service.resolveAccount("emp@example.com", null, null, null);

        assertThat(response.role()).isEqualTo(UserRole.EMPLOYEE);
        assertThat(response.phoneRequired()).isTrue();
    }

    @Test
    void resolve_configuredAdminEmail_isAdminAndPhoneNotRequired() {
        accountProperties.setAdminEmails(List.of("admin@example.com"));
        when(accountRepository.findByEmailIgnoreCase("admin@example.com")).thenReturn(Optional.empty());

        AccountResponse response = service.resolveAccount("admin@example.com", null, null, null);

        // Allowlist wins before owner/employee checks, so those repos aren't consulted.
        assertThat(response.role()).isEqualTo(UserRole.ADMIN);
        assertThat(response.phoneRequired()).isFalse();
        verifyNoInteractions(businessRepository, employeeRepository);
    }

    @Test
    void resolve_existingAdmin_droppedFromAllowlist_isDemoted() {
        // The allowlist is the single source of truth: an account no longer listed is demoted to its
        // data-derived role on the next login (no sticky admin). Here it now owns a business -> OWNER.
        UserAccount existing = UserAccount.builder()
                .id(UUID.randomUUID())
                .email("boss@example.com")
                .role(UserRole.ADMIN)
                .phoneVerified(false)
                .build();
        when(accountRepository.findByEmailIgnoreCase("boss@example.com")).thenReturn(Optional.of(existing));
        when(businessRepository.existsByOwnerEmailIgnoreCaseAndActiveTrue("boss@example.com")).thenReturn(true);

        AccountResponse response = service.resolveAccount("boss@example.com", null, null, null);

        assertThat(response.role()).isEqualTo(UserRole.OWNER);
        assertThat(existing.getRole()).isEqualTo(UserRole.OWNER);
    }

    @Test
    void resolve_existingClient_becomesOwner_andKeepsPhoneVerified() {
        // Was a client who has now registered a business -> becomes owner,
        // but the already-verified phone state is preserved.
        UserAccount existing = UserAccount.builder()
                .id(UUID.randomUUID())
                .email("grown@example.com")
                .role(UserRole.CLIENT)
                .phoneNumber("+40712345678")
                .phoneVerified(true)
                .build();
        when(businessRepository.existsByOwnerEmailIgnoreCaseAndActiveTrue("grown@example.com")).thenReturn(true);
        when(accountRepository.findByEmailIgnoreCase("grown@example.com")).thenReturn(Optional.of(existing));

        AccountResponse response = service.resolveAccount("grown@example.com", null, null, null);

        assertThat(response.role()).isEqualTo(UserRole.OWNER);
        assertThat(response.phoneVerified()).isTrue();
        assertThat(existing.getRole()).isEqualTo(UserRole.OWNER);
    }

    @Test
    void resolve_newAccount_seedsNameAndAvatarFromGoogle() {
        when(businessRepository.existsByOwnerEmailIgnoreCaseAndActiveTrue("new@example.com")).thenReturn(false);
        when(employeeRepository.existsByEmailIgnoreCaseAndActiveTrue("new@example.com")).thenReturn(false);
        when(accountRepository.findByEmailIgnoreCase("new@example.com")).thenReturn(Optional.empty());

        AccountResponse response = service.resolveAccount("new@example.com", "Alex", "Burada", "https://pic");

        assertThat(response.firstName()).isEqualTo("Alex");
        assertThat(response.lastName()).isEqualTo("Burada");
        assertThat(response.imageUrl()).isEqualTo("https://pic");
    }

    @Test
    void resolve_existingAccount_keepsEditedNameAndDoesNotResurrectDeletedAvatar() {
        UserAccount existing = UserAccount.builder()
                .id(UUID.randomUUID())
                .email("set@example.com")
                .role(UserRole.CLIENT)
                .firstName("Edited")
                .lastName("Name")
                .imageUrl(null) // the user removed their photo
                .phoneVerified(false)
                .build();
        when(businessRepository.existsByOwnerEmailIgnoreCaseAndActiveTrue("set@example.com")).thenReturn(false);
        when(employeeRepository.existsByEmailIgnoreCaseAndActiveTrue("set@example.com")).thenReturn(false);
        when(accountRepository.findByEmailIgnoreCase("set@example.com")).thenReturn(Optional.of(existing));

        AccountResponse response = service.resolveAccount("set@example.com", "Google", "Person", "https://pic");

        assertThat(response.firstName()).isEqualTo("Edited"); // existing edit is not overwritten
        assertThat(response.lastName()).isEqualTo("Name");
        assertThat(response.imageUrl()).isNull();             // not resurrected on a non-new account
    }
}
