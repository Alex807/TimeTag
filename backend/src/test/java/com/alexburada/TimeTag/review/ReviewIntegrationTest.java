package com.alexburada.TimeTag.review;

import com.alexburada.TimeTag.appointment.entity.Appointment;
import com.alexburada.TimeTag.appointment.enums.AppointmentStatus;
import com.alexburada.TimeTag.appointment.repository.AppointmentRepository;
import com.alexburada.TimeTag.business.entity.Address;
import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.business.enums.BusinessCategory;
import com.alexburada.TimeTag.business.repository.BusinessRepository;
import com.alexburada.TimeTag.offering.entity.Service;
import com.alexburada.TimeTag.offering.enums.ServiceCategory;
import com.alexburada.TimeTag.offering.repository.ServiceRepository;
import com.alexburada.TimeTag.registration.entity.Employee;
import com.alexburada.TimeTag.registration.repository.EmployeeRepository;
import com.alexburada.TimeTag.review.dto.ReviewReplyRequest;
import com.alexburada.TimeTag.review.dto.ReviewRequest;
import com.alexburada.TimeTag.review.dto.ReviewResponse;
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
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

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
class ReviewIntegrationTest {

    private static final String CLIENT_TOKEN = "client-token";
    private static final String OWNER_TOKEN = "owner-token";

    private final MockMvc mockMvc;
    private final ObjectMapper objectMapper;
    private final BusinessRepository businessRepository;
    private final ServiceRepository serviceRepository;
    private final EmployeeRepository employeeRepository;
    private final AppointmentRepository appointmentRepository;

    @MockitoBean
    private GoogleTokenVerifier googleTokenVerifier;

    private Business business;
    private Service service;
    private Employee employee;
    private Appointment completedAppointment;

    @BeforeEach
    void authStubs() {
        when(googleTokenVerifier.verify(CLIENT_TOKEN))
                .thenReturn(Optional.of(new AuthenticatedUser("client@example.com", "Client One", null)));
        when(googleTokenVerifier.verify(OWNER_TOKEN))
                .thenReturn(Optional.of(new AuthenticatedUser("owner@example.com", "Maria", null)));
    }

    @BeforeEach
    void seed() {
        business = businessRepository.save(Business.builder()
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

        // A finished visit, two days ago — the only kind of appointment that can be reviewed.
        Instant pastStart = Instant.now().minus(Duration.ofDays(2));
        completedAppointment = appointmentRepository.save(Appointment.builder()
                .business(business)
                .service(service)
                .employee(employee)
                .clientEmail("client@example.com")
                .clientName("Client One")
                .startTime(pastStart)
                .endTime(pastStart.plus(Duration.ofMinutes(30)))
                .status(AppointmentStatus.COMPLETED)
                .build());
    }

    @Test
    void review_endToEnd_createPublicReadSummaryAndOwnerReply() throws Exception {
        // 1. The client reviews the completed appointment.
        String reviewJson = mockMvc.perform(
                        post("/api/v1/appointments/{id}/review", completedAppointment.getId())
                                .header("Authorization", "Bearer " + CLIENT_TOKEN)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(new ReviewRequest(5, "Superb!"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rating").value(5))
                .andExpect(jsonPath("$.comment").value("Superb!"))
                .andReturn().getResponse().getContentAsString();
        ReviewResponse review = objectMapper.readValue(reviewJson, ReviewResponse.class);

        // 2. The review is publicly visible on the business, no authentication needed.
        mockMvc.perform(get("/api/v1/businesses/{businessId}/reviews", business.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].comment").value("Superb!"));

        // 3. The public aggregate reflects it.
        mockMvc.perform(get("/api/v1/businesses/{businessId}/reviews/summary", business.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averageRating").value(5.0))
                .andExpect(jsonPath("$.reviewCount").value(1));

        // 4. The owner replies, and the reply shows up in the public list.
        mockMvc.perform(put("/api/v1/reviews/{reviewId}/reply", review.id())
                        .header("Authorization", "Bearer " + OWNER_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ReviewReplyRequest("Multumim!"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ownerReply").value("Multumim!"));

        mockMvc.perform(get("/api/v1/businesses/{businessId}/reviews", business.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].ownerReply").value("Multumim!"));
    }

    @Test
    void createReview_onUnfinishedAppointment_returnsUnprocessableEntity() throws Exception {
        Instant futureStart = Instant.now().plus(Duration.ofDays(1));
        Appointment confirmed = appointmentRepository.save(Appointment.builder()
                .business(business)
                .service(service)
                .employee(employee)
                .clientEmail("client@example.com")
                .clientName("Client One")
                .startTime(futureStart)
                .endTime(futureStart.plus(Duration.ofMinutes(30)))
                .status(AppointmentStatus.CONFIRMED)
                .build());

        mockMvc.perform(post("/api/v1/appointments/{id}/review", confirmed.getId())
                        .header("Authorization", "Bearer " + CLIENT_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ReviewRequest(5, "Prea devreme"))))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void createReview_twiceForTheSameAppointment_returnsConflict() throws Exception {
        mockMvc.perform(post("/api/v1/appointments/{id}/review", completedAppointment.getId())
                        .header("Authorization", "Bearer " + CLIENT_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ReviewRequest(4, "Prima recenzie"))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/appointments/{id}/review", completedAppointment.getId())
                        .header("Authorization", "Bearer " + CLIENT_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ReviewRequest(1, "A doua recenzie"))))
                .andExpect(status().isConflict());
    }
}
