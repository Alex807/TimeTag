package com.alexburada.TimeTag.availability;

import com.alexburada.TimeTag.availability.dto.AvailableSlotsResponse;
import com.alexburada.TimeTag.availability.dto.WeeklyScheduleRequest;
import com.alexburada.TimeTag.availability.dto.WorkingHoursUpsertRequest;
import com.alexburada.TimeTag.availability.entity.WorkingHours;
import com.alexburada.TimeTag.availability.repository.WorkingHoursRepository;
import com.alexburada.TimeTag.breaks.dto.CreateBreakRequest;
import com.alexburada.TimeTag.business.entity.Address;
import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.business.enums.BusinessCategory;
import com.alexburada.TimeTag.business.repository.BusinessRepository;
import com.alexburada.TimeTag.offering.entity.EmployeeService;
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
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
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
class AvailabilityIntegrationTest {

    private static final String OWNER_TOKEN = "owner-token";
    private static final String EMPLOYEE_TOKEN = "employee-token";
    private static final String CLIENT_TOKEN = "client-token";
    private static final ZoneId BUCHAREST = ZoneId.of("Europe/Bucharest");

    private final MockMvc mockMvc;
    private final ObjectMapper objectMapper;
    private final BusinessRepository businessRepository;
    private final ServiceRepository serviceRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeServiceRepository employeeServiceRepository;
    private final WorkingHoursRepository workingHoursRepository;

    @MockitoBean
    private GoogleTokenVerifier googleTokenVerifier;

    private Service service;
    private Employee employee;
    private LocalDate targetDate;

    @BeforeEach
    void authStubs() {
        when(googleTokenVerifier.verify(OWNER_TOKEN))
                .thenReturn(Optional.of(new AuthenticatedUser("owner@example.com", "Maria", null)));
        when(googleTokenVerifier.verify(EMPLOYEE_TOKEN))
                .thenReturn(Optional.of(new AuthenticatedUser("ana@4am.com", "Ana Pop", null)));
        when(googleTokenVerifier.verify(CLIENT_TOKEN))
                .thenReturn(Optional.of(new AuthenticatedUser("client@example.com", "Client One", null)));
    }

    @BeforeEach
    void seed() {
        Business business = businessRepository.save(Business.builder()
                .businessName("4am beauty")
                .businessCategory(BusinessCategory.BEAUTY)
                .primaryEmail("contact@4am.com")
                .primaryPhoneNumber("0700000000")
                .physicalAddress(Address.builder()
                        .streetName("Calea Dorobantilor").streetNumber(5).city("Bucuresti")
                        .zipCode("010101").district("Bucuresti").build())
                .ownerEmail("owner@example.com")
                .build());

        service = serviceRepository.save(Service.builder()
                .business(business)
                .name("Haircut")
                .description("Men's haircut")
                .price(new BigDecimal("50.00"))
                .durationMinutes(30)
                .category(ServiceCategory.HAIR)
                .active(true)
                .build());

        employee = employeeRepository.save(Employee.builder()
                .businessId(business.getId())
                .pendingRegistrationId(UUID.randomUUID())
                .name("Ana Pop")
                .email("ana@4am.com")
                .build());

        employeeServiceRepository.save(EmployeeService.builder()
                .employee(employee).service(service).build());

        targetDate = LocalDate.now(BUCHAREST).plusDays(7);
    }

    @Test
    void setWeeklySchedule_asOwner_persistsAndIsReadable() throws Exception {
        WeeklyScheduleRequest schedule = new WeeklyScheduleRequest(List.of(
                new WorkingHoursUpsertRequest(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(17, 0)),
                new WorkingHoursUpsertRequest(DayOfWeek.TUESDAY, LocalTime.of(10, 0), LocalTime.of(18, 0))));

        mockMvc.perform(put("/api/v1/employees/{employeeId}/working-hours", employee.getId())
                        .header("Authorization", "Bearer " + OWNER_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(schedule)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get("/api/v1/employees/{employeeId}/working-hours", employee.getId())
                        .header("Authorization", "Bearer " + OWNER_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].dayOfWeek").value("MONDAY"));

        List<WorkingHours> saved = workingHoursRepository.findByEmployee_Id(employee.getId());
        assertThat(saved).hasSize(2);
    }

    @Test
    void employeeBreak_blocksTheOverlappingSlot() throws Exception {
        workingHoursRepository.save(WorkingHours.builder()
                .employee(employee)
                .dayOfWeek(targetDate.getDayOfWeek())
                .startTime(LocalTime.of(9, 0))
                .endTime(LocalTime.of(17, 0))
                .build());

        AvailableSlotsResponse before = fetchSlots();
        Instant blocked = before.employees().get(0).slots().get(0);

        CreateBreakRequest breakRequest =
                new CreateBreakRequest(blocked, blocked.plus(Duration.ofMinutes(30)), "Pauza de pranz");

        mockMvc.perform(post("/api/v1/employees/me/breaks")
                        .param("employeeId", employee.getId().toString())
                        .header("Authorization", "Bearer " + EMPLOYEE_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(breakRequest)))
                .andExpect(status().isCreated());

        AvailableSlotsResponse after = fetchSlots();
        assertThat(after.employees().get(0).slots()).doesNotContain(blocked);
    }

    private AvailableSlotsResponse fetchSlots() throws Exception {
        String json = mockMvc.perform(get("/api/v1/services/{id}/available-slots", service.getId())
                        .param("date", targetDate.toString())
                        .header("Authorization", "Bearer " + CLIENT_TOKEN))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readValue(json, AvailableSlotsResponse.class);
    }
}
