package com.alexburada.TimeTag.appointment;

import com.alexburada.TimeTag.appointment.dto.AppointmentResponse;
import com.alexburada.TimeTag.appointment.dto.CreateAppointmentRequest;
import com.alexburada.TimeTag.appointment.dto.RescheduleRequest;
import com.alexburada.TimeTag.appointment.entity.Appointment;
import com.alexburada.TimeTag.appointment.enums.AppointmentStatus;
import com.alexburada.TimeTag.appointment.repository.AppointmentRepository;
import com.alexburada.TimeTag.availability.dto.AvailableSlotsResponse;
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
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
class AppointmentIntegrationTest {

    private static final String CLIENT_TOKEN = "client-token";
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

    private Service service;
    private Employee employee;
    private LocalDate targetDate;

    @BeforeEach
    void authStubs() {
        when(googleTokenVerifier.verify(CLIENT_TOKEN))
                .thenReturn(Optional.of(new AuthenticatedUser("client@example.com", "Client One", null)));
    }

    @BeforeEach
    void seed() {
        Address address = Address.builder()
                .streetName("Calea Dorobantilor").streetNumber(5).city("Bucuresti")
                .zipCode("010101").district("Bucuresti").build();
        Business business = businessRepository.save(Business.builder()
                .businessName("4am beauty")
                .businessCategory(BusinessCategory.BEAUTY)
                .primaryEmail("contact@4am.com")
                .primaryPhoneNumber("0700000000")
                .physicalAddress(address)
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

        // A future date so all generated slots are in the future; schedule that weekday 09:00–17:00.
        targetDate = LocalDate.now(BUCHAREST).plusDays(7);
        workingHoursRepository.save(WorkingHours.builder()
                .employee(employee)
                .dayOfWeek(targetDate.getDayOfWeek())
                .startTime(LocalTime.of(9, 0))
                .endTime(LocalTime.of(17, 0))
                .build());
    }

    private AvailableSlotsResponse fetchSlots() throws Exception {
        String json = mockMvc.perform(get("/api/v1/services/{id}/available-slots", service.getId())
                        .param("date", targetDate.toString())
                        .header("Authorization", "Bearer " + CLIENT_TOKEN))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readValue(json, AvailableSlotsResponse.class);
    }

    @Test
    void booking_endToEnd_slotsBookDoubleBookListCancel() throws Exception {
        // 1. Slots are available for the scheduled day.
        AvailableSlotsResponse slots = fetchSlots();
        assertThat(slots.employees()).isNotEmpty();
        assertThat(slots.employees().get(0).slots()).isNotEmpty();
        Instant chosen = slots.employees().get(0).slots().get(0);

        CreateAppointmentRequest request =
                new CreateAppointmentRequest(service.getId(), employee.getId(), chosen, "see you");

        // 2. Book it.
        String bookedJson = mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + CLIENT_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.serviceName").value("Haircut"))
                .andReturn().getResponse().getContentAsString();
        AppointmentResponse booked = objectMapper.readValue(bookedJson, AppointmentResponse.class);

        // 3. The same slot can't be booked twice.
        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + CLIENT_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());

        // 4. It appears under "my appointments".
        mockMvc.perform(get("/api/v1/appointments/me").header("Authorization", "Bearer " + CLIENT_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].serviceName").value("Haircut"));

        // 5. The booked time is no longer offered.
        assertThat(fetchSlots().employees().get(0).slots()).doesNotContain(chosen);

        // 6. Cancel it.
        mockMvc.perform(patch("/api/v1/appointments/{id}/cancel", booked.id())
                        .header("Authorization", "Bearer " + CLIENT_TOKEN))
                .andExpect(status().isNoContent());

        // 7. The slot is free again.
        assertThat(fetchSlots().employees().get(0).slots()).contains(chosen);
    }

    @Test
    void createAppointment_noToken_returnsUnauthorized() throws Exception {
        CreateAppointmentRequest request = new CreateAppointmentRequest(
                service.getId(), employee.getId(), Instant.now().plusSeconds(3600), null);

        mockMvc.perform(post("/api/v1/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void reschedule_endToEnd_movesAppointmentAndSwapsTheFreeSlots() throws Exception {
        // Book the first offered slot.
        Instant original = fetchSlots().employees().get(0).slots().get(0);
        CreateAppointmentRequest request =
                new CreateAppointmentRequest(service.getId(), employee.getId(), original, null);
        String bookedJson = mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + CLIENT_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        AppointmentResponse booked = objectMapper.readValue(bookedJson, AppointmentResponse.class);

        // Move it to the first slot still free after the booking.
        Instant newStart = fetchSlots().employees().get(0).slots().get(0);
        String movedJson = mockMvc.perform(patch("/api/v1/appointments/{id}/reschedule", booked.id())
                        .header("Authorization", "Bearer " + CLIENT_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RescheduleRequest(newStart))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andReturn().getResponse().getContentAsString();
        AppointmentResponse moved = objectMapper.readValue(movedJson, AppointmentResponse.class);
        assertThat(moved.startTime()).isEqualTo(newStart);

        // The old time is offered again, the new time is not.
        var slotsAfter = fetchSlots().employees().get(0).slots();
        assertThat(slotsAfter).contains(original);
        assertThat(slotsAfter).doesNotContain(newStart);
    }

    @Test
    void createAppointment_employeeNotQualified_returnsUnprocessableEntity() throws Exception {
        // A colleague who exists but was never assigned to the service.
        Employee unqualified = employeeRepository.save(Employee.builder()
                .businessId(employee.getBusinessId())
                .pendingRegistrationId(UUID.randomUUID())
                .name("Ion Ionescu")
                .email("ion@4am.com")
                .build());

        Instant chosen = fetchSlots().employees().get(0).slots().get(0);
        CreateAppointmentRequest request =
                new CreateAppointmentRequest(service.getId(), unqualified.getId(), chosen, null);

        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + CLIENT_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity());

        assertThat(appointmentRepository.count()).isZero();
    }

    @Test
    void createAppointment_clientAlreadyBookedElsewhere_returnsConflict() throws Exception {
        // A second qualified colleague, on the same schedule that day.
        Employee colleague = employeeRepository.save(Employee.builder()
                .businessId(employee.getBusinessId())
                .pendingRegistrationId(UUID.randomUUID())
                .name("Ioana Radu")
                .email("ioana@4am.com")
                .build());
        employeeServiceRepository.save(EmployeeService.builder()
                .employee(colleague).service(service).build());
        workingHoursRepository.save(WorkingHours.builder()
                .employee(colleague)
                .dayOfWeek(targetDate.getDayOfWeek())
                .startTime(LocalTime.of(9, 0))
                .endTime(LocalTime.of(17, 0))
                .build());

        // The client books a slot with the first employee...
        Instant chosen = fetchSlots().employees().stream()
                .filter(slots -> slots.employeeId().equals(employee.getId()))
                .findFirst().orElseThrow()
                .slots().get(0);
        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + CLIENT_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateAppointmentRequest(service.getId(), employee.getId(), chosen, null))))
                .andExpect(status().isCreated());

        // ...so the same time is still free for the colleague, but not for this client.
        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + CLIENT_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateAppointmentRequest(service.getId(), colleague.getId(), chosen, null))))
                .andExpect(status().isConflict());
    }

    @Test
    void reschedule_unknownAppointment_returnsNotFound() throws Exception {
        mockMvc.perform(patch("/api/v1/appointments/{id}/reschedule", UUID.randomUUID())
                        .header("Authorization", "Bearer " + CLIENT_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RescheduleRequest(Instant.now().plus(Duration.ofDays(1))))))
                .andExpect(status().isNotFound());
    }

    @Test
    void reschedule_lessThanSixHoursBeforeStart_returnsUnprocessableEntity() throws Exception {
        // Seed a confirmed appointment starting in two hours — inside the client cutoff window.
        Instant soonStart = Instant.now().plus(Duration.ofHours(2));
        Appointment soon = appointmentRepository.save(Appointment.builder()
                .business(service.getBusiness())
                .service(service)
                .employee(employee)
                .clientEmail("client@example.com")
                .clientName("Client One")
                .startTime(soonStart)
                .endTime(soonStart.plus(Duration.ofMinutes(30)))
                .status(AppointmentStatus.CONFIRMED)
                .build());

        mockMvc.perform(patch("/api/v1/appointments/{id}/reschedule", soon.getId())
                        .header("Authorization", "Bearer " + CLIENT_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RescheduleRequest(soonStart.plus(Duration.ofHours(3))))))
                .andExpect(status().isUnprocessableEntity());

        Appointment unchanged = appointmentRepository.findById(soon.getId()).orElseThrow();
        assertThat(unchanged.getStartTime()).isEqualTo(soonStart);
    }
}
