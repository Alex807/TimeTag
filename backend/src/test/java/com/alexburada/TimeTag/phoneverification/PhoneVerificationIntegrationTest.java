package com.alexburada.TimeTag.phoneverification;

import com.alexburada.TimeTag.account.entity.UserAccount;
import com.alexburada.TimeTag.account.enums.UserRole;
import com.alexburada.TimeTag.account.repository.UserAccountRepository;
import com.alexburada.TimeTag.phoneverification.dto.ConfirmPhoneCodeRequest;
import com.alexburada.TimeTag.phoneverification.dto.SetPhoneNumberRequest;
import com.alexburada.TimeTag.phoneverification.entity.PhoneVerificationCode;
import com.alexburada.TimeTag.phoneverification.repository.PhoneVerificationCodeRepository;
import com.alexburada.TimeTag.phoneverification.sms.SmsSender;
import com.alexburada.TimeTag.security.AuthenticatedUser;
import com.alexburada.TimeTag.security.GoogleTokenVerifier;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestConstructor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.web.servlet.RequestBuilder;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
@RequiredArgsConstructor
class PhoneVerificationIntegrationTest {

    private static final String CLIENT_TOKEN = "client-token";
    private static final String CLIENT_EMAIL = "client@example.com";

    private final MockMvc mockMvc;
    private final ObjectMapper objectMapper;
    private final UserAccountRepository accountRepository;
    private final PhoneVerificationCodeRepository codeRepository;

    @MockitoBean
    private GoogleTokenVerifier googleTokenVerifier;

    // Test seam: captures the SMS instead of sending it, so the code can be read back from the text.
    @MockitoBean
    private SmsSender smsSender;

    @BeforeEach
    void seedAccountAndAuth() {
        when(googleTokenVerifier.verify(CLIENT_TOKEN))
                .thenReturn(Optional.of(new AuthenticatedUser(CLIENT_EMAIL, "Client One", null)));

        accountRepository.save(UserAccount.builder()
                .email(CLIENT_EMAIL)
                .role(UserRole.CLIENT)
                .phoneVerified(false)
                .build());
    }

    /** Requests a code for the given number and returns the plain code captured from the mocked SMS. */
    private String requestCodeAndCapture(String rawPhoneNumber, String expectedE164) throws Exception {
        mockMvc.perform(post("/api/v1/accounts/me/phone/verification")
                        .header("Authorization", "Bearer " + CLIENT_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SetPhoneNumberRequest(rawPhoneNumber))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CODE_SENT"));

        ArgumentCaptor<String> smsText = ArgumentCaptor.forClass(String.class);
        verify(smsSender).send(eq(expectedE164), smsText.capture());
        String text = smsText.getValue();
        return text.substring(text.lastIndexOf(' ') + 1);
    }

    private RequestBuilder confirmRequest(String code) {
        return post("/api/v1/accounts/me/phone/verification/confirm")
                .header("Authorization", "Bearer " + CLIENT_TOKEN)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new ConfirmPhoneCodeRequest(code)));
    }

    @Test
    void phoneVerification_endToEnd_requestCodeThenConfirm() throws Exception {
        String code = requestCodeAndCapture("0712 345 678", "+40712345678");
        assertThat(code).hasSize(6);

        mockMvc.perform(post("/api/v1/accounts/me/phone/verification/confirm")
                        .header("Authorization", "Bearer " + CLIENT_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ConfirmPhoneCodeRequest(code))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("VERIFIED"));

        UserAccount account = accountRepository.findByEmailIgnoreCase(CLIENT_EMAIL).orElseThrow();
        assertThat(account.isPhoneVerified()).isTrue();
        assertThat(account.getPhoneNumber()).isEqualTo("+40712345678");
    }

    @Test
    void confirm_wrongCode_returnsBadRequestAndStaysUnverified() throws Exception {
        String code = requestCodeAndCapture("0712345678", "+40712345678");
        String wrongCode = code.equals("000000") ? "111111" : "000000";

        mockMvc.perform(post("/api/v1/accounts/me/phone/verification/confirm")
                        .header("Authorization", "Bearer " + CLIENT_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ConfirmPhoneCodeRequest(wrongCode))))
                .andExpect(status().isBadRequest());

        UserAccount account = accountRepository.findByEmailIgnoreCase(CLIENT_EMAIL).orElseThrow();
        assertThat(account.isPhoneVerified()).isFalse();
    }

    @Test
    void confirm_expiredCode_returnsGoneAndStaysUnverified() throws Exception {
        String code = requestCodeAndCapture("0712345678", "+40712345678");

        // Age the code artificially: push its expiry into the past straight in the database.
        UUID accountId = accountRepository.findByEmailIgnoreCase(CLIENT_EMAIL).orElseThrow().getId();
        PhoneVerificationCode stored = codeRepository
                .findFirstByAccount_IdAndConsumedFalseOrderByCreatedAtDesc(accountId).orElseThrow();
        stored.setExpiresAt(Instant.now().minusSeconds(1));
        codeRepository.save(stored);

        mockMvc.perform(confirmRequest(code))
                .andExpect(status().isGone());

        UserAccount account = accountRepository.findByEmailIgnoreCase(CLIENT_EMAIL).orElseThrow();
        assertThat(account.isPhoneVerified()).isFalse();
    }

    @Test
    void confirm_tooManyWrongAttempts_locksTheCode() throws Exception {
        String code = requestCodeAndCapture("0712345678", "+40712345678");
        String wrongCode = code.equals("000000") ? "111111" : "000000";

        // The default limit allows 5 submissions; each wrong one is a plain 400.
        for (int attempt = 0; attempt < 5; attempt++) {
            mockMvc.perform(confirmRequest(wrongCode))
                    .andExpect(status().isBadRequest());
        }

        // From here the code is locked outright: even the correct code is refused.
        mockMvc.perform(confirmRequest(code))
                .andExpect(status().isTooManyRequests());

        UserAccount account = accountRepository.findByEmailIgnoreCase(CLIENT_EMAIL).orElseThrow();
        assertThat(account.isPhoneVerified()).isFalse();
    }

    @Test
    void requestCode_repeatedImmediately_hitsTheResendCooldown() throws Exception {
        requestCodeAndCapture("0712345678", "+40712345678");

        mockMvc.perform(post("/api/v1/accounts/me/phone/verification")
                        .header("Authorization", "Bearer " + CLIENT_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SetPhoneNumberRequest("0712345678"))))
                .andExpect(status().isTooManyRequests());
    }
}
