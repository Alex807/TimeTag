package com.alexburada.TimeTag.registration;

import com.alexburada.TimeTag.business.entity.Address;
import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.business.enums.BusinessCategory;
import com.alexburada.TimeTag.business.enums.SupportedCurrency;
import com.alexburada.TimeTag.business.repository.BusinessRepository;
import com.alexburada.TimeTag.registration.dto.CreatePendingRegistrationRequest;
import com.alexburada.TimeTag.registration.dto.CreateRegistrationTokenRequest;
import com.alexburada.TimeTag.registration.dto.EmployeeResponse;
import com.alexburada.TimeTag.registration.dto.PendingRegistrationResponse;
import com.alexburada.TimeTag.registration.dto.RegistrationTokenResponse;
import com.alexburada.TimeTag.registration.entity.Employee;
import com.alexburada.TimeTag.registration.entity.PendingEmployeeRegistration;
import com.alexburada.TimeTag.registration.entity.RegistrationToken;
import com.alexburada.TimeTag.registration.enums.RegistrationStatus;
import com.alexburada.TimeTag.registration.notification.EmailNotificationService;
import com.alexburada.TimeTag.registration.repository.EmployeeRepository;
import com.alexburada.TimeTag.registration.repository.PendingEmployeeRegistrationRepository;
import com.alexburada.TimeTag.registration.repository.RegistrationTokenRepository;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestConstructor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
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
class EmployeeRegistrationIntegrationTest {

    private final MockMvc mockMvc;
    private final ObjectMapper objectMapper;
    private final BusinessRepository businessRepository;
    private final RegistrationTokenRepository tokenRepository;
    private final PendingEmployeeRegistrationRepository pendingRepo;
    private final EmployeeRepository employeeRepository;

    @MockitoBean
    private EmailNotificationService emailNotificationService;

    private Business business;

    @BeforeEach
    void seedBusiness() {
        Address address = Address.builder()
                .streetName("Strada Mare")
                .streetNumber(10)
                .city("Bucuresti")
                .zipCode("010101")
                .country("Romania")
                .build();

        business = businessRepository.save(Business.builder()
                .businessName("Acme Corp")
                .businessCategory(BusinessCategory.RESTAURANT)
                .primaryEmail("contact@acme.com")
                .primaryPhoneNumber("0700000000")
                .physicalAddress(address)
                .currency(SupportedCurrency.RON)
                .ownerEmail("owner@example.com")
                .build());
    }

    @Test
    void employeeRegistration_endToEnd_tokenToApprovedEmployee() throws Exception {
        // 1. owner creates the registration token
        CreateRegistrationTokenRequest createToken =
                new CreateRegistrationTokenRequest(business.getId(), "owner@example.com", 5);

        String tokenJson = mockMvc.perform(post("/api/v1/registration-tokens")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createToken)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.usedCount").value(0))
                .andExpect(jsonPath("$.active").value(true))
                .andReturn().getResponse().getContentAsString();

        RegistrationTokenResponse token =
                objectMapper.readValue(tokenJson, RegistrationTokenResponse.class);
        assertThat(token.tokenValue()).isNotBlank();

        // 2. employee submits a pending registration using the shared token
        CreatePendingRegistrationRequest submit = new CreatePendingRegistrationRequest(
                token.tokenValue(), "John Doe", "https://img.example/john.png", "john@example.com");

        String pendingJson = mockMvc.perform(post("/api/v1/employee-registrations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(submit)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.employeeName").value("John Doe"))
                .andReturn().getResponse().getContentAsString();

        PendingRegistrationResponse pending =
                objectMapper.readValue(pendingJson, PendingRegistrationResponse.class);

        RegistrationToken tokenAfterSubmit = tokenRepository.findById(token.id()).orElseThrow();
        assertThat(tokenAfterSubmit.getUsedCount()).isEqualTo(1);
        assertThat(tokenAfterSubmit.isActive()).isTrue();
        verify(emailNotificationService)
                .notifyOwnerPendingRegistration("owner@example.com", "Acme Corp", "John Doe");

        // 3. owner approves, promoting the pending row into an employee
        String employeeJson = mockMvc.perform(
                        patch("/api/v1/employee-registrations/{id}/approve", pending.id())
                                .param("ownerEmail", "owner@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("John Doe"))
                .andExpect(jsonPath("$.email").value("john@example.com"))
                .andReturn().getResponse().getContentAsString();

        EmployeeResponse employeeResponse =
                objectMapper.readValue(employeeJson, EmployeeResponse.class);

        List<Employee> employees = employeeRepository.findByBusinessId(business.getId());
        assertThat(employees).hasSize(1);
        Employee employee = employees.getFirst();
        assertThat(employee.getId()).isEqualTo(employeeResponse.id());
        assertThat(employee.getName()).isEqualTo("John Doe");
        assertThat(employee.getEmail()).isEqualTo("john@example.com");
        assertThat(employee.getImageUrl()).isEqualTo("https://img.example/john.png");
        assertThat(employee.getPendingRegistrationId()).isEqualTo(pending.id());

        PendingEmployeeRegistration pendingAfterApprove =
                pendingRepo.findById(pending.id()).orElseThrow();
        assertThat(pendingAfterApprove.getStatus()).isEqualTo(RegistrationStatus.APPROVED);
        verify(emailNotificationService)
                .notifyEmployeeApproved("john@example.com", "John Doe", "Acme Corp");
    }

    @Test
    void approveRegistration_wrongOwner_returnsForbidden() throws Exception {
        RegistrationToken token = tokenRepository.save(RegistrationToken.builder()
                .businessId(business.getId())
                .tokenValue(UUID.randomUUID().toString())
                .maxUses(5)
                .usedCount(1)
                .active(true)
                .build());

        PendingEmployeeRegistration pending = pendingRepo.save(PendingEmployeeRegistration.builder()
                .businessId(business.getId())
                .registrationTokenId(token.getId())
                .employeeName("John Doe")
                .employeeEmail("john@example.com")
                .status(RegistrationStatus.PENDING)
                .build());

        mockMvc.perform(patch("/api/v1/employee-registrations/{id}/approve", pending.getId())
                        .param("ownerEmail", "intruder@example.com"))
                .andExpect(status().isForbidden());
    }

    @Test
    void submitPending_exhaustedToken_returnsUnprocessableEntity() throws Exception {
        RegistrationToken exhausted = tokenRepository.save(RegistrationToken.builder()
                .businessId(business.getId())
                .tokenValue(UUID.randomUUID().toString())
                .maxUses(1)
                .usedCount(1)
                .active(true)
                .build());

        CreatePendingRegistrationRequest submit = new CreatePendingRegistrationRequest(
                exhausted.getTokenValue(), "Jane Roe", null, "jane@example.com");

        mockMvc.perform(post("/api/v1/employee-registrations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(submit)))
                .andExpect(status().isUnprocessableEntity());
    }
}
