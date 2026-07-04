package com.alexburada.TimeTag.account;

import com.alexburada.TimeTag.account.dto.ResolveAccountRequest;
import com.alexburada.TimeTag.account.dto.UpdateProfileRequest;
import com.alexburada.TimeTag.account.entity.UserAccount;
import com.alexburada.TimeTag.account.enums.UserRole;
import com.alexburada.TimeTag.account.repository.UserAccountRepository;
import com.alexburada.TimeTag.business.entity.Address;
import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.business.enums.BusinessCategory;
import com.alexburada.TimeTag.business.repository.BusinessRepository;
import com.alexburada.TimeTag.security.AuthenticatedUser;
import com.alexburada.TimeTag.security.GoogleTokenVerifier;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestConstructor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
@RequiredArgsConstructor
class AccountIntegrationTest {

    private static final String CLIENT_TOKEN = "client-token";
    private static final String OWNER_TOKEN = "owner-token";

    private final MockMvc mockMvc;
    private final ObjectMapper objectMapper;
    private final UserAccountRepository accountRepository;
    private final BusinessRepository businessRepository;

    @MockitoBean
    private GoogleTokenVerifier googleTokenVerifier;

    @BeforeEach
    void authStubs() {
        when(googleTokenVerifier.verify(CLIENT_TOKEN))
                .thenReturn(Optional.of(new AuthenticatedUser("ioana@example.com", "Ioana Pop", null)));
        when(googleTokenVerifier.verify(OWNER_TOKEN))
                .thenReturn(Optional.of(new AuthenticatedUser("owner@example.com", "Maria", null)));
    }

    @Test
    void resolve_firstLogin_createsAccountWithClientRole() throws Exception {
        ResolveAccountRequest request = new ResolveAccountRequest("Ioana", "Pop", null);

        mockMvc.perform(post("/api/v1/accounts/resolve")
                        .header("Authorization", "Bearer " + CLIENT_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ioana@example.com"))
                .andExpect(jsonPath("$.role").value("CLIENT"))
                .andExpect(jsonPath("$.phoneVerified").value(false))
                .andExpect(jsonPath("$.phoneRequired").value(true));

        UserAccount saved = accountRepository.findByEmailIgnoreCase("ioana@example.com").orElseThrow();
        assertThat(saved.getRole()).isEqualTo(UserRole.CLIENT);
        assertThat(saved.getFirstName()).isEqualTo("Ioana");
        assertThat(saved.isPhoneVerified()).isFalse();
    }

    @Test
    void resolve_ownerOfActiveBusiness_getsOwnerRole() throws Exception {
        businessRepository.save(Business.builder()
                .businessName("Eleganza")
                .businessCategory(BusinessCategory.BEAUTY)
                .primaryEmail("contact@eleganza.com")
                .primaryPhoneNumber("0700000000")
                .physicalAddress(Address.builder()
                        .streetName("Strada Mare").streetNumber(10).city("Timisoara")
                        .zipCode("300001").district("Timis").build())
                .ownerEmail("owner@example.com")
                .build());

        mockMvc.perform(post("/api/v1/accounts/resolve")
                        .header("Authorization", "Bearer " + OWNER_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ResolveAccountRequest(null, null, null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("OWNER"))
                // Owners are exempt from phone verification (see AccountServiceImpl.requiresPhone).
                .andExpect(jsonPath("$.phoneRequired").value(false));

        UserAccount saved = accountRepository.findByEmailIgnoreCase("owner@example.com").orElseThrow();
        assertThat(saved.getRole()).isEqualTo(UserRole.OWNER);
    }

    @Test
    void updateProfile_changesNameAndDescription() throws Exception {
        mockMvc.perform(post("/api/v1/accounts/resolve")
                        .header("Authorization", "Bearer " + CLIENT_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ResolveAccountRequest("Ioana", "Pop", null))))
                .andExpect(status().isOk());

        UpdateProfileRequest update = new UpdateProfileRequest("Ioana-Maria", "Popescu", "Clientă fidelă");

        mockMvc.perform(patch("/api/v1/accounts/me")
                        .header("Authorization", "Bearer " + CLIENT_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Ioana-Maria"))
                .andExpect(jsonPath("$.lastName").value("Popescu"))
                .andExpect(jsonPath("$.description").value("Clientă fidelă"));

        UserAccount saved = accountRepository.findByEmailIgnoreCase("ioana@example.com").orElseThrow();
        assertThat(saved.getFirstName()).isEqualTo("Ioana-Maria");
        assertThat(saved.getDescription()).isEqualTo("Clientă fidelă");
    }
}
