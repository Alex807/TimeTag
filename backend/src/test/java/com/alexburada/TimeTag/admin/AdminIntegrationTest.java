package com.alexburada.TimeTag.admin;

import com.alexburada.TimeTag.account.entity.UserAccount;
import com.alexburada.TimeTag.account.enums.UserRole;
import com.alexburada.TimeTag.account.repository.UserAccountRepository;
import com.alexburada.TimeTag.business.entity.Address;
import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.business.enums.BusinessCategory;
import com.alexburada.TimeTag.business.repository.BusinessRepository;
import com.alexburada.TimeTag.cloudinary.CloudinaryService;
import com.alexburada.TimeTag.security.AuthenticatedUser;
import com.alexburada.TimeTag.security.GoogleTokenVerifier;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestConstructor;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
@TestPropertySource(properties = "timetag.account.admin-emails=admin@example.com")
@RequiredArgsConstructor
class AdminIntegrationTest {

    private static final String ADMIN_TOKEN = "admin-token";
    private static final String CLIENT_TOKEN = "client-token";

    private final MockMvc mockMvc;
    private final UserAccountRepository accountRepository;
    private final BusinessRepository businessRepository;

    @MockitoBean
    private GoogleTokenVerifier googleTokenVerifier;

    // Test seam: the wipe also clears the Cloudinary folders; no real call should leave the test.
    @MockitoBean
    private CloudinaryService cloudinaryService;

    @BeforeEach
    void authStubs() {
        when(googleTokenVerifier.verify(ADMIN_TOKEN))
                .thenReturn(Optional.of(new AuthenticatedUser("admin@example.com", "Admin", null)));
        when(googleTokenVerifier.verify(CLIENT_TOKEN))
                .thenReturn(Optional.of(new AuthenticatedUser("client@example.com", "Client One", null)));
    }

    @BeforeEach
    void seed() {
        accountRepository.save(UserAccount.builder()
                .email("client@example.com")
                .role(UserRole.CLIENT)
                .phoneVerified(false)
                .build());

        businessRepository.save(Business.builder()
                .businessName("4am beauty")
                .businessCategory(BusinessCategory.BEAUTY)
                .primaryEmail("contact@4am.com")
                .primaryPhoneNumber("0700000000")
                .physicalAddress(Address.builder()
                        .streetName("Calea Dorobantilor").streetNumber(5).city("Bucuresti")
                        .zipCode("010101").district("Bucuresti").build())
                .ownerEmail("owner@example.com")
                .build());
    }

    @Test
    void stats_asAdmin_returnsAggregateCounts() throws Exception {
        mockMvc.perform(get("/api/v1/admin/stats")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.businessesTotal").value(1))
                .andExpect(jsonPath("$.businessesActive").value(1))
                .andExpect(jsonPath("$.usersTotal").value(1))
                .andExpect(jsonPath("$.clients").value(1));
    }

    @Test
    void adminEndpoints_asRegularUser_returnForbidden() throws Exception {
        mockMvc.perform(get("/api/v1/admin/stats")
                        .header("Authorization", "Bearer " + CLIENT_TOKEN))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/admin/system-data")
                        .header("Authorization", "Bearer " + CLIENT_TOKEN))
                .andExpect(status().isForbidden());

        // Nothing was touched by the rejected calls.
        assertThat(businessRepository.count()).isEqualTo(1);
        assertThat(accountRepository.count()).isEqualTo(1);
    }

    @Test
    void deleteSystemData_asAdmin_wipesAllData() throws Exception {
        mockMvc.perform(delete("/api/v1/admin/system-data")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN))
                .andExpect(status().isNoContent());

        assertThat(businessRepository.count()).isZero();
        assertThat(accountRepository.count()).isZero();
        verify(cloudinaryService).deleteAllUploads();
    }
}
