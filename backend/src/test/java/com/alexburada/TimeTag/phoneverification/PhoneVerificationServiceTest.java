package com.alexburada.TimeTag.phoneverification;

import com.alexburada.TimeTag.account.entity.UserAccount;
import com.alexburada.TimeTag.account.enums.UserRole;
import com.alexburada.TimeTag.account.repository.UserAccountRepository;
import com.alexburada.TimeTag.exception.AccountNotFoundException;
import com.alexburada.TimeTag.exception.InvalidPhoneCodeException;
import com.alexburada.TimeTag.exception.InvalidPhoneNumberException;
import com.alexburada.TimeTag.exception.PhoneCodeAttemptsExceededException;
import com.alexburada.TimeTag.exception.PhoneCodeExpiredException;
import com.alexburada.TimeTag.exception.PhoneVerificationCooldownException;
import com.alexburada.TimeTag.phoneverification.dto.PhoneVerificationResponse;
import com.alexburada.TimeTag.phoneverification.entity.PhoneVerificationCode;
import com.alexburada.TimeTag.phoneverification.enums.PhoneVerificationStatus;
import com.alexburada.TimeTag.phoneverification.repository.PhoneVerificationCodeRepository;
import com.alexburada.TimeTag.phoneverification.service.PhoneVerificationServiceImpl;
import com.alexburada.TimeTag.phoneverification.sms.SmsProperties;
import com.alexburada.TimeTag.phoneverification.sms.SmsSender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PhoneVerificationServiceTest {

    @Mock
    private UserAccountRepository accountRepository;
    @Mock
    private PhoneVerificationCodeRepository codeRepository;
    @Mock
    private SmsSender smsSender;
    @Mock
    private PasswordEncoder passwordEncoder;

    // Real properties so the tests exercise the actual defaults (6 digits,
    // 300s TTL, 5 attempts, 60s cooldown).
    private final SmsProperties smsProperties = new SmsProperties();

    private PhoneVerificationServiceImpl service;

    private UUID accountId;
    private String email;
    private UserAccount account;

    @BeforeEach
    void setUp() {
        service = new PhoneVerificationServiceImpl(
                accountRepository, codeRepository, smsSender, smsProperties, passwordEncoder);

        accountId = UUID.randomUUID();
        email = "client@example.com";
        account = UserAccount.builder()
                .id(accountId)
                .email(email)
                .role(UserRole.CLIENT)
                .phoneVerified(false)
                .build();
    }

    private PhoneVerificationCode code(String hash, int attemptCount, int maxAttempts, Instant expiresAt) {
        return PhoneVerificationCode.builder()
                .id(UUID.randomUUID())
                .account(account)
                .phoneNumber("+40712345678")
                .codeHash(hash)
                .expiresAt(expiresAt)
                .attemptCount(attemptCount)
                .maxAttempts(maxAttempts)
                .consumed(false)
                .createdAt(Instant.now())
                .lastSentAt(Instant.now())
                .build();
    }

    // ─── requestCode ──────────────────────────────────────────────────────────

    @Test
    void requestCode_succeeds_normalizesHashesStoresAndSends() {
        when(accountRepository.findByEmailIgnoreCase(email)).thenReturn(Optional.of(account));
        when(codeRepository.findFirstByAccount_IdAndConsumedFalseOrderByCreatedAtDesc(accountId))
                .thenReturn(Optional.empty());
        when(passwordEncoder.encode(anyString())).thenReturn("HASHED");

        PhoneVerificationResponse response = service.requestCode(email,"0712345678");

        // The stored code: hashed value, defaults applied, fresh and unused.
        ArgumentCaptor<PhoneVerificationCode> codeCaptor = ArgumentCaptor.forClass(PhoneVerificationCode.class);
        verify(codeRepository).deleteByAccount_Id(accountId); // single active code
        verify(codeRepository).save(codeCaptor.capture());
        PhoneVerificationCode saved = codeCaptor.getValue();
        assertThat(saved.getCodeHash()).isEqualTo("HASHED");
        assertThat(saved.getMaxAttempts()).isEqualTo(5);
        assertThat(saved.getAttemptCount()).isZero();
        assertThat(saved.isConsumed()).isFalse();
        assertThat(saved.getPhoneNumber()).isEqualTo("+40712345678");
        assertThat(saved.getAccount()).isSameAs(account);
        assertThat(saved.getExpiresAt()).isAfter(Instant.now());

        // The number is stored on the account but stays unverified.
        verify(accountRepository).save(account);
        assertThat(account.getPhoneNumber()).isEqualTo("+40712345678");
        assertThat(account.isPhoneVerified()).isFalse();

        // The SMS carries the plaintext code that was hashed.
        ArgumentCaptor<String> codeText = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
        verify(passwordEncoder).encode(codeText.capture());
        verify(smsSender).send(eq("+40712345678"), body.capture());
        assertThat(codeText.getValue()).hasSize(6).containsOnlyDigits();
        assertThat(body.getValue()).isEqualTo("Your TimeTag verification code is: " + codeText.getValue());

        assertThat(response.status()).isEqualTo(PhoneVerificationStatus.CODE_SENT);
        assertThat(response.maskedPhoneNumber()).isEqualTo("+40 *** *** *78");
        assertThat(response.expiresAt()).isNotNull();
    }

    @Test
    void requestCode_accountNotFound_throws() {
        when(accountRepository.findByEmailIgnoreCase(email)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.requestCode(email,"0712345678"))
                .isInstanceOf(AccountNotFoundException.class);

        verify(codeRepository, never()).save(any());
        verify(smsSender, never()).send(any(), any());
    }

    @Test
    void requestCode_invalidPhoneNumber_throws() {
        when(accountRepository.findByEmailIgnoreCase(email)).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> service.requestCode(email,"12345"))
                .isInstanceOf(InvalidPhoneNumberException.class);

        verify(codeRepository, never()).deleteByAccount_Id(any());
        verify(codeRepository, never()).save(any());
        verify(smsSender, never()).send(any(), any());
    }

    @Test
    void requestCode_withinCooldown_throws() {
        when(accountRepository.findByEmailIgnoreCase(email)).thenReturn(Optional.of(account));
        // An existing code sent just now -> still inside the 60s cooldown.
        when(codeRepository.findFirstByAccount_IdAndConsumedFalseOrderByCreatedAtDesc(accountId))
                .thenReturn(Optional.of(code("HASHED", 0, 5, Instant.now().plusSeconds(300))));

        assertThatThrownBy(() -> service.requestCode(email,"0712345678"))
                .isInstanceOf(PhoneVerificationCooldownException.class);

        verify(codeRepository, never()).deleteByAccount_Id(any());
        verify(codeRepository, never()).save(any());
        verify(smsSender, never()).send(any(), any());
    }

    // ─── confirmCode ──────────────────────────────────────────────────────────

    @Test
    void confirmCode_correctCode_marksVerifiedAndConsumed() {
        account.setPhoneNumber("+40712345678");
        PhoneVerificationCode active = code("HASHED", 0, 5, Instant.now().plusSeconds(300));

        when(accountRepository.findByEmailIgnoreCase(email)).thenReturn(Optional.of(account));
        when(codeRepository.findFirstByAccount_IdAndConsumedFalseOrderByCreatedAtDesc(accountId))
                .thenReturn(Optional.of(active));
        when(passwordEncoder.matches("123456", "HASHED")).thenReturn(true);

        PhoneVerificationResponse response = service.confirmCode(email,"123456");

        assertThat(active.isConsumed()).isTrue();
        assertThat(account.isPhoneVerified()).isTrue();
        verify(accountRepository).save(account);
        assertThat(response.status()).isEqualTo(PhoneVerificationStatus.VERIFIED);
        assertThat(response.expiresAt()).isNull();
    }

    @Test
    void confirmCode_wrongCode_throwsAndCountsAttempt() {
        PhoneVerificationCode active = code("HASHED", 0, 5, Instant.now().plusSeconds(300));

        when(accountRepository.findByEmailIgnoreCase(email)).thenReturn(Optional.of(account));
        when(codeRepository.findFirstByAccount_IdAndConsumedFalseOrderByCreatedAtDesc(accountId))
                .thenReturn(Optional.of(active));
        when(passwordEncoder.matches("000000", "HASHED")).thenReturn(false);

        assertThatThrownBy(() -> service.confirmCode(email,"000000"))
                .isInstanceOf(InvalidPhoneCodeException.class);

        // The attempt is counted and persisted even though the call failed.
        assertThat(active.getAttemptCount()).isEqualTo(1);
        verify(codeRepository, times(1)).save(active);
        assertThat(active.isConsumed()).isFalse();
        assertThat(account.isPhoneVerified()).isFalse();
        verify(accountRepository, never()).save(any());
    }

    @Test
    void confirmCode_noActiveCode_throws() {
        when(accountRepository.findByEmailIgnoreCase(email)).thenReturn(Optional.of(account));
        when(codeRepository.findFirstByAccount_IdAndConsumedFalseOrderByCreatedAtDesc(accountId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.confirmCode(email,"123456"))
                .isInstanceOf(PhoneCodeExpiredException.class)
                .hasMessageContaining("No active");
    }

    @Test
    void confirmCode_expiredCode_throwsAndDoesNotCountAttempt() {
        PhoneVerificationCode expired = code("HASHED", 0, 5, Instant.now().minusSeconds(10));

        when(accountRepository.findByEmailIgnoreCase(email)).thenReturn(Optional.of(account));
        when(codeRepository.findFirstByAccount_IdAndConsumedFalseOrderByCreatedAtDesc(accountId))
                .thenReturn(Optional.of(expired));

        assertThatThrownBy(() -> service.confirmCode(email,"123456"))
                .isInstanceOf(PhoneCodeExpiredException.class)
                .hasMessageContaining("expired");

        assertThat(expired.getAttemptCount()).isZero();
        verify(codeRepository, never()).save(any());
        verify(passwordEncoder, never()).matches(any(), any());
    }

    @Test
    void confirmCode_tooManyAttempts_throws() {
        PhoneVerificationCode exhausted = code("HASHED", 5, 5, Instant.now().plusSeconds(300));

        when(accountRepository.findByEmailIgnoreCase(email)).thenReturn(Optional.of(account));
        when(codeRepository.findFirstByAccount_IdAndConsumedFalseOrderByCreatedAtDesc(accountId))
                .thenReturn(Optional.of(exhausted));

        assertThatThrownBy(() -> service.confirmCode(email,"123456"))
                .isInstanceOf(PhoneCodeAttemptsExceededException.class);

        verify(codeRepository, never()).save(any());
        verify(passwordEncoder, never()).matches(any(), any());
    }

    @Test
    void confirmCode_accountNotFound_throws() {
        when(accountRepository.findByEmailIgnoreCase(email)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.confirmCode(email,"123456"))
                .isInstanceOf(AccountNotFoundException.class);
    }
}
