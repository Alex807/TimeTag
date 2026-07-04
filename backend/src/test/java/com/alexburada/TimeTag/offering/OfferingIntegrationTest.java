package com.alexburada.TimeTag.offering;

import com.alexburada.TimeTag.business.entity.Address;
import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.business.enums.BusinessCategory;
import com.alexburada.TimeTag.business.repository.BusinessRepository;
import com.alexburada.TimeTag.offering.dto.AssignEmployeeRequest;
import com.alexburada.TimeTag.offering.dto.ServiceCreateRequest;
import com.alexburada.TimeTag.offering.dto.ServiceResponse;
import com.alexburada.TimeTag.offering.dto.ServiceUpdateRequest;
import com.alexburada.TimeTag.offering.entity.Service;
import com.alexburada.TimeTag.offering.enums.ServiceCategory;
import com.alexburada.TimeTag.offering.repository.EmployeeServiceRepository;
import com.alexburada.TimeTag.offering.repository.ServiceRepository;
import com.alexburada.TimeTag.registration.entity.Employee;
import com.alexburada.TimeTag.registration.repository.EmployeeRepository;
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

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
@RequiredArgsConstructor
class OfferingIntegrationTest {

    private static final String OWNER_TOKEN = "owner-token";

    private final MockMvc mockMvc;
    private final ObjectMapper objectMapper;
    private final BusinessRepository businessRepository;
    private final ServiceRepository serviceRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeServiceRepository employeeServiceRepository;

    @MockitoBean
    private GoogleTokenVerifier googleTokenVerifier;

    private Business business;
    private Employee employee;

    @BeforeEach
    void seed() {
        when(googleTokenVerifier.verify(OWNER_TOKEN))
                .thenReturn(Optional.of(new AuthenticatedUser("owner@example.com", "Maria", null)));

        business = businessRepository.save(Business.builder()
                .businessName("Eleganza")
                .businessCategory(BusinessCategory.BEAUTY)
                .primaryEmail("contact@eleganza.com")
                .primaryPhoneNumber("0700000000")
                .physicalAddress(Address.builder()
                        .streetName("Strada Mare").streetNumber(10).city("Timisoara")
                        .zipCode("300001").district("Timis").build())
                .ownerEmail("owner@example.com")
                .build());

        employee = employeeRepository.save(Employee.builder()
                .businessId(business.getId())
                .pendingRegistrationId(UUID.randomUUID())
                .name("Ana Pop")
                .email("ana@eleganza.com")
                .build());
    }

    private Service seedService() {
        return serviceRepository.save(Service.builder()
                .business(business)
                .name("Tuns")
                .description("Tuns clasic")
                .price(new BigDecimal("50.00"))
                .durationMinutes(30)
                .category(ServiceCategory.HAIR)
                .active(true)
                .build());
    }

    @Test
    void serviceLifecycle_endToEnd_createListUpdateSoftDelete() throws Exception {
        ServiceCreateRequest create = new ServiceCreateRequest(
                business.getId(), "Tuns", "Tuns clasic", new BigDecimal("50.00"), 30, ServiceCategory.HAIR);

        // 1. Create the service.
        String json = mockMvc.perform(post("/api/v1/services")
                        .header("Authorization", "Bearer " + OWNER_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(create)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Tuns"))
                .andExpect(jsonPath("$.durationMinutes").value(30))
                .andReturn().getResponse().getContentAsString();
        ServiceResponse created = objectMapper.readValue(json, ServiceResponse.class);

        // 2. It shows up in the owner's catalog.
        mockMvc.perform(get("/api/v1/services")
                        .param("businessId", business.getId().toString())
                        .header("Authorization", "Bearer " + OWNER_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // 3. Update its name, price and duration.
        ServiceUpdateRequest update = new ServiceUpdateRequest(
                "Tuns modern", "Tuns si styling", new BigDecimal("65.00"), 45, ServiceCategory.HAIR);
        mockMvc.perform(put("/api/v1/services/{id}", created.id())
                        .header("Authorization", "Bearer " + OWNER_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Tuns modern"))
                .andExpect(jsonPath("$.durationMinutes").value(45));

        // 4. Soft-delete it: the catalog empties but the row survives with active = false.
        mockMvc.perform(delete("/api/v1/services/{id}", created.id())
                        .header("Authorization", "Bearer " + OWNER_TOKEN))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/services")
                        .param("businessId", business.getId().toString())
                        .header("Authorization", "Bearer " + OWNER_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        Service stored = serviceRepository.findById(created.id()).orElseThrow();
        assertThat(stored.isActive()).isFalse();
        assertThat(stored.getPrice()).isEqualByComparingTo("65.00");
    }

    @Test
    void staffAssignment_endToEnd_assignIdempotentlyThenUnassign() throws Exception {
        Service service = seedService();
        AssignEmployeeRequest assign = new AssignEmployeeRequest(employee.getId());

        // Assign the employee; assigning a second time is a documented no-op.
        for (int call = 0; call < 2; call++) {
            mockMvc.perform(post("/api/v1/services/{id}/employees", service.getId())
                            .header("Authorization", "Bearer " + OWNER_TOKEN)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(assign)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.name").value("Ana Pop"));
        }

        mockMvc.perform(get("/api/v1/services/{id}/employees", service.getId())
                        .header("Authorization", "Bearer " + OWNER_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].employeeId").value(employee.getId().toString()));

        mockMvc.perform(delete("/api/v1/services/{serviceId}/employees/{employeeId}",
                        service.getId(), employee.getId())
                        .header("Authorization", "Bearer " + OWNER_TOKEN))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/services/{id}/employees", service.getId())
                        .header("Authorization", "Bearer " + OWNER_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void updateService_unknownId_returnsNotFound() throws Exception {
        ServiceUpdateRequest update = new ServiceUpdateRequest(
                "Tuns modern", null, new BigDecimal("65.00"), 45, ServiceCategory.HAIR);

        mockMvc.perform(put("/api/v1/services/{id}", UUID.randomUUID())
                        .header("Authorization", "Bearer " + OWNER_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isNotFound());
    }

    @Test
    void assignEmployee_fromAnotherBusiness_returnsUnprocessableEntity() throws Exception {
        Service service = seedService();

        Business other = businessRepository.save(Business.builder()
                .businessName("Rival")
                .businessCategory(BusinessCategory.BEAUTY)
                .primaryEmail("contact@rival.com")
                .primaryPhoneNumber("0711111111")
                .physicalAddress(Address.builder()
                        .streetName("Strada Mica").streetNumber(2).city("Timisoara")
                        .zipCode("300002").district("Timis").build())
                .ownerEmail("rival@example.com")
                .build());
        Employee outsider = employeeRepository.save(Employee.builder()
                .businessId(other.getId())
                .pendingRegistrationId(UUID.randomUUID())
                .name("Ion Ionescu")
                .build());

        mockMvc.perform(post("/api/v1/services/{id}/employees", service.getId())
                        .header("Authorization", "Bearer " + OWNER_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AssignEmployeeRequest(outsider.getId()))))
                .andExpect(status().isUnprocessableEntity());

        assertThat(employeeServiceRepository
                .existsByEmployee_IdAndService_Id(outsider.getId(), service.getId())).isFalse();
    }
}
