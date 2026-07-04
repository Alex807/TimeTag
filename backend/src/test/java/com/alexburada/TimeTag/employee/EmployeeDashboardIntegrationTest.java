package com.alexburada.TimeTag.employee;

import com.alexburada.TimeTag.appointment.entity.Appointment;
import com.alexburada.TimeTag.appointment.enums.AppointmentStatus;
import com.alexburada.TimeTag.appointment.repository.AppointmentRepository;
import com.alexburada.TimeTag.availability.entity.WorkingHours;
import com.alexburada.TimeTag.availability.repository.WorkingHoursRepository;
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
import com.alexburada.TimeTag.registration.notification.EmailNotificationService;
import com.alexburada.TimeTag.registration.repository.EmployeeRepository;
import com.alexburada.TimeTag.security.AuthenticatedUser;
import com.alexburada.TimeTag.security.GoogleTokenVerifier;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestConstructor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
@RequiredArgsConstructor
class EmployeeDashboardIntegrationTest {

    private static final String EMPLOYEE_TOKEN = "employee-token";
    private static final String INTRUDER_TOKEN = "intruder-token";
    private static final ZoneId BUCHAREST = ZoneId.of("Europe/Bucharest");

    private final MockMvc mockMvc;
    private final ObjectMapper objectMapper;
    private final BusinessRepository businessRepository;
    private final ServiceRepository serviceRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeServiceRepository employeeServiceRepository;
    private final WorkingHoursRepository workingHoursRepository;
    private final AppointmentRepository appointmentRepository;

    @MockitoBean
    private GoogleTokenVerifier googleTokenVerifier;

    @MockitoBean
    private EmailNotificationService emailNotificationService;

    private Employee employee;
    private Appointment appointment;
    private LocalDate targetDate;

    @BeforeEach
    void authStubs() {
        when(googleTokenVerifier.verify(EMPLOYEE_TOKEN))
                .thenReturn(Optional.of(new AuthenticatedUser("ana@4am.com", "Ana Pop", null)));
        when(googleTokenVerifier.verify(INTRUDER_TOKEN))
                .thenReturn(Optional.of(new AuthenticatedUser("intruder@example.com", "Intruder", null)));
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

        Service service = serviceRepository.save(Service.builder()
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
        workingHoursRepository.save(WorkingHours.builder()
                .employee(employee)
                .dayOfWeek(targetDate.getDayOfWeek())
                .startTime(LocalTime.of(9, 0))
                .endTime(LocalTime.of(17, 0))
                .build());

        Instant start = targetDate.atTime(10, 0).atZone(BUCHAREST).toInstant();
        appointment = appointmentRepository.save(Appointment.builder()
                .business(business)
                .service(service)
                .employee(employee)
                .clientEmail("client@example.com")
                .clientName("Client One")
                .startTime(start)
                .endTime(start.plus(Duration.ofMinutes(30)))
                .status(AppointmentStatus.CONFIRMED)
                .build());
    }

    @Test
    void dashboard_showsOwnMembershipsAppointmentsAndSchedule() throws Exception {
        mockMvc.perform(get("/api/v1/employees/me")
                        .header("Authorization", "Bearer " + EMPLOYEE_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].businessName").value("4am beauty"));

        mockMvc.perform(get("/api/v1/employees/me/appointments")
                        .param("employeeId", employee.getId().toString())
                        .param("weekStart", targetDate.toString())
                        .header("Authorization", "Bearer " + EMPLOYEE_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].clientName").value("Client One"))
                .andExpect(jsonPath("$[0].serviceName").value("Haircut"));

        mockMvc.perform(get("/api/v1/employees/me/working-hours")
                        .param("employeeId", employee.getId().toString())
                        .header("Authorization", "Bearer " + EMPLOYEE_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void dashboard_someoneElsesEmployeeId_returnsForbidden() throws Exception {
        mockMvc.perform(get("/api/v1/employees/me/appointments")
                        .param("employeeId", employee.getId().toString())
                        .param("weekStart", targetDate.toString())
                        .header("Authorization", "Bearer " + INTRUDER_TOKEN))
                .andExpect(status().isForbidden());
    }

    @Test
    void reminder_endToEnd_sendsEmailWithEmployeeReplyToAndStampsIt() throws Exception {
        mockMvc.perform(post("/api/v1/employees/me/appointments/{appointmentId}/reminder", appointment.getId())
                        .param("employeeId", employee.getId().toString())
                        .header("Authorization", "Bearer " + EMPLOYEE_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sentAt").exists());

        verify(emailNotificationService).notifyClientAppointmentReminder(
                eq("client@example.com"), eq("Client One"), eq("4am beauty"),
                eq("Haircut"), any(), eq("Ana Pop"), eq("ana@4am.com"));

        Appointment reminded = appointmentRepository.findById(appointment.getId()).orElseThrow();
        assertThat(reminded.getReminderSentAt()).isNotNull();
    }

    @Test
    void reminder_repeatInsideCooldown_returnsTooManyRequests() throws Exception {
        mockMvc.perform(post("/api/v1/employees/me/appointments/{appointmentId}/reminder", appointment.getId())
                        .param("employeeId", employee.getId().toString())
                        .header("Authorization", "Bearer " + EMPLOYEE_TOKEN))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/employees/me/appointments/{appointmentId}/reminder", appointment.getId())
                        .param("employeeId", employee.getId().toString())
                        .header("Authorization", "Bearer " + EMPLOYEE_TOKEN))
                .andExpect(status().isTooManyRequests());
    }
}
