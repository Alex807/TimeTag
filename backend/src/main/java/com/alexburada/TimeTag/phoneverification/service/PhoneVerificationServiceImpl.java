package com.alexburada.TimeTag.phoneverification.service;

import com.alexburada.TimeTag.account.entity.UserAccount;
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
import com.alexburada.TimeTag.phoneverification.sms.SmsProperties;
import com.alexburada.TimeTag.phoneverification.sms.SmsSender;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PhoneVerificationServiceImpl implements PhoneVerificationService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserAccountRepository accountRepository;
    private final PhoneVerificationCodeRepository codeRepository;
    private final SmsSender smsSender;
    private final SmsProperties smsProperties;
    private final PasswordEncoder phoneCodePasswordEncoder;

    @Override
    @Transactional
    public PhoneVerificationResponse requestCode(String email, String rawPhoneNumber) {
        UserAccount account = accountRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new AccountNotFoundException(
                        "Account for '" + email + "' was not found."));
        UUID accountId = account.getId();

        String e164 = toRomanianE164(rawPhoneNumber);

        // Enforce the resend cooldown against the most recent active code.
        codeRepository.findFirstByAccount_IdAndConsumedFalseOrderByCreatedAtDesc(accountId)
                .ifPresent(existing -> {
                    Instant nextAllowed = existing.getLastSentAt()
                            .plusSeconds(smsProperties.getResendCooldownSeconds());
                    if (Instant.now().isBefore(nextAllowed)) {
                        throw new PhoneVerificationCooldownException(
                                "Please wait before requesting another verification code.");
                    }
                });

        // Keep a single active code per account: clear any previous ones.
        codeRepository.deleteByAccount_Id(accountId);

        String plainCode = generateNumericCode(smsProperties.getCodeLength());
        Instant now = Instant.now();

        PhoneVerificationCode code = PhoneVerificationCode.builder()
                .account(account)
                .phoneNumber(e164)
                .codeHash(phoneCodePasswordEncoder.encode(plainCode))
                .expiresAt(now.plusSeconds(smsProperties.getCodeTtlSeconds()))
                .attemptCount(0)
                .maxAttempts(smsProperties.getMaxAttempts())
                .consumed(false)
                .lastSentAt(now)
                .build();
        codeRepository.save(code);

        // Persist the number now (so a resend doesn't require re-sending it),
        // but it stays unverified until a code is successfully confirmed.
        account.setPhoneNumber(e164);
        account.setPhoneVerified(false);
        accountRepository.save(account);

        smsSender.send(e164, "Your TimeTag verification code is: " + plainCode);

        return new PhoneVerificationResponse(
                PhoneVerificationStatus.CODE_SENT, mask(e164), code.getExpiresAt());
    }

    // Validation exceptions are excluded from rollback so the attempt counter
    // increment below still persists when the submitted code is wrong.
    @Override
    @Transactional(noRollbackFor = {
            InvalidPhoneCodeException.class,
            PhoneCodeAttemptsExceededException.class
    })
    public PhoneVerificationResponse confirmCode(String email, String submittedCode) {
        UserAccount account = accountRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new AccountNotFoundException(
                        "Account for '" + email + "' was not found."));
        UUID accountId = account.getId();

        PhoneVerificationCode code = codeRepository
                .findFirstByAccount_IdAndConsumedFalseOrderByCreatedAtDesc(accountId)
                .orElseThrow(() -> new PhoneCodeExpiredException(
                        "No active verification code. Please request a new one."));

        if (Instant.now().isAfter(code.getExpiresAt())) {
            throw new PhoneCodeExpiredException(
                    "This verification code has expired. Please request a new one.");
        }

        if (code.getAttemptCount() >= code.getMaxAttempts()) {
            throw new PhoneCodeAttemptsExceededException(
                    "Too many incorrect attempts. Please request a new code.");
        }

        // Count this attempt before checking, and persist it even on a wrong
        // code (see noRollbackFor above) so the attempt limit actually holds.
        code.setAttemptCount(code.getAttemptCount() + 1);
        codeRepository.save(code);

        if (!phoneCodePasswordEncoder.matches(submittedCode, code.getCodeHash())) {
            throw new InvalidPhoneCodeException("Incorrect verification code.");
        }

        code.setConsumed(true);
        codeRepository.save(code);

        account.setPhoneVerified(true);
        accountRepository.save(account);

        return new PhoneVerificationResponse(
                PhoneVerificationStatus.VERIFIED, mask(account.getPhoneNumber()), null);
    }

    // --- helpers ---------------------------------------------------------

    // Builds a fresh random numeric code on every request (each digit picked
    // independently from a SecureRandom) — never a fixed or predictable value,
    // including for the log provider. Kept as simple as possible.
    private String generateNumericCode(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(RANDOM.nextInt(10));
        }
        return sb.toString();
    }

    /**
     * Normalizes the common Romanian phone formats to E.164 (+407XXXXXXXX).
     * Romania-only for now; the DTO carries the first-line format guard.
     */
    private String toRomanianE164(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new InvalidPhoneNumberException("Phone number is required.");
        }
        String digits = raw.replaceAll("[\\s\\-()]", "");
        String national;
        if (digits.startsWith("+40")) {
            national = digits.substring(3);
        } else if (digits.startsWith("0040")) {
            national = digits.substring(4);
        } else if (digits.startsWith("40")) {
            national = digits.substring(2);
        } else if (digits.startsWith("0")) {
            national = digits.substring(1);
        } else {
            national = digits;
        }
        // Romanian mobile numbers are 9 national digits starting with 7.
        if (!national.matches("7\\d{8}")) {
            throw new InvalidPhoneNumberException(
                    "Enter a valid Romanian mobile number (e.g. 07XX XXX XXX).");
        }
        return "+40" + national;
    }

    private String mask(String e164) {
        // Reveal only the country code and the last two digits.
        String tail = e164.substring(e164.length() - 2);
        return "+40 *** *** *" + tail;
    }
}
