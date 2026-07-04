package com.alexburada.TimeTag.business;

import com.alexburada.TimeTag.business.dto.AddressDto;
import com.alexburada.TimeTag.business.dto.BusinessRegistrationRequest;
import com.alexburada.TimeTag.business.dto.BusinessResponse;
import com.alexburada.TimeTag.business.entity.Address;
import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.business.enums.BusinessCategory;
import com.alexburada.TimeTag.business.repository.BusinessRepository;
import com.alexburada.TimeTag.geocoding.GeoLocation;
import com.alexburada.TimeTag.geocoding.GeocodingService;
import com.alexburada.TimeTag.offering.entity.Service;
import com.alexburada.TimeTag.offering.enums.ServiceCategory;
import com.alexburada.TimeTag.offering.repository.ServiceRepository;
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
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.anyString;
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
class BusinessIntegrationTest {

    private static final String OWNER_TOKEN = "owner-token";
    private static final String INTRUDER_TOKEN = "intruder-token";

    private final MockMvc mockMvc;
    private final ObjectMapper objectMapper;
    private final BusinessRepository businessRepository;
    private final ServiceRepository serviceRepository;

    @MockitoBean
    private GoogleTokenVerifier googleTokenVerifier;

    // Test seam: no real Nominatim call; every address resolves to fixed coordinates.
    @MockitoBean
    private GeocodingService geocodingService;

    @BeforeEach
    void authStubs() {
        when(googleTokenVerifier.verify(OWNER_TOKEN))
                .thenReturn(Optional.of(new AuthenticatedUser("owner@example.com", "Maria", null)));
        when(googleTokenVerifier.verify(INTRUDER_TOKEN))
                .thenReturn(Optional.of(new AuthenticatedUser("intruder@example.com", "Intruder", null)));
        when(geocodingService.geocode(anyString()))
                .thenReturn(Optional.of(new GeoLocation(45.7538, 21.2257)));
    }

    private BusinessRegistrationRequest registrationRequest() {
        return new BusinessRegistrationRequest(
                "Eleganza",
                "Eleganza SRL",
                BusinessCategory.BEAUTY,
                "https://img.example/logo.png",
                List.of("https://img.example/g1.png", "https://img.example/g2.png"),
                null,
                "contact@eleganza.com",
                "0700000000",
                new AddressDto("Strada Mare", 10, "Timisoara", "300001", "Timis"));
    }

    private Business seedBusiness() {
        return businessRepository.save(Business.builder()
                .businessName("Eleganza")
                .businessCategory(BusinessCategory.BEAUTY)
                .primaryEmail("contact@eleganza.com")
                .primaryPhoneNumber("0700000000")
                .physicalAddress(Address.builder()
                        .streetName("Strada Mare").streetNumber(10).city("Timisoara")
                        .zipCode("300001").district("Timis").build())
                .ownerEmail("owner@example.com")
                .build());
    }

    @Test
    void registerBusiness_endToEnd_savesGalleryAndGeocodedCoordinates() throws Exception {
        String json = mockMvc.perform(post("/api/v1/business")
                        .header("Authorization", "Bearer " + OWNER_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registrationRequest())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.businessName").value("Eleganza"))
                .andExpect(jsonPath("$.ownerEmail").value("owner@example.com"))
                .andExpect(jsonPath("$.galleryImages.length()").value(2))
                .andReturn().getResponse().getContentAsString();

        BusinessResponse response = objectMapper.readValue(json, BusinessResponse.class);

        Business saved = businessRepository.findById(response.id()).orElseThrow();
        assertThat(saved.getGalleryImages())
                .containsExactly("https://img.example/g1.png", "https://img.example/g2.png");
        assertThat(saved.getCoordinates()).isNotNull();
        assertThat(saved.getCoordinates().getLatitude()).isCloseTo(45.7538, within(0.0001));
    }

    @Test
    void registerBusiness_blankName_returnsValidationErrors() throws Exception {
        BusinessRegistrationRequest invalid = new BusinessRegistrationRequest(
                "",
                null,
                BusinessCategory.BEAUTY,
                null,
                null,
                null,
                "contact@eleganza.com",
                "0700000000",
                new AddressDto("Strada Mare", 10, "Timisoara", "300001", "Timis"));

        mockMvc.perform(post("/api/v1/business")
                        .header("Authorization", "Bearer " + OWNER_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors[0]")
                        .value("businessName: Business name is required"));

        assertThat(businessRepository.count()).isZero();
    }

    @Test
    void registerBusiness_malformedJson_returnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/business")
                        .header("Authorization", "Bearer " + OWNER_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"businessName\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request body is missing or malformed."));

        assertThat(businessRepository.count()).isZero();
    }

    @Test
    void updateBusiness_byAnotherUser_returnsForbidden() throws Exception {
        Business business = seedBusiness();

        // Same field names as the update request, so the JSON maps one-to-one.
        mockMvc.perform(put("/api/v1/business/{id}", business.getId())
                        .header("Authorization", "Bearer " + INTRUDER_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registrationRequest())))
                .andExpect(status().isForbidden());

        Business unchanged = businessRepository.findById(business.getId()).orElseThrow();
        assertThat(unchanged.getOwnerEmail()).isEqualTo("owner@example.com");
    }

    @Test
    void deleteBusiness_softDeletes_andDropsOutOfPublicDiscovery() throws Exception {
        Business business = seedBusiness();
        serviceRepository.save(Service.builder()
                .business(business)
                .name("Tuns")
                .description("Tuns dama")
                .price(new BigDecimal("80.00"))
                .durationMinutes(45)
                .category(ServiceCategory.HAIR)
                .active(true)
                .build());

        // Publicly visible before: the profile answers and the search finds the service.
        mockMvc.perform(get("/api/v1/business/{id}", business.getId()))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/search/services").param("location", "Timisoara"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.length()").value(1));

        mockMvc.perform(delete("/api/v1/business/{id}", business.getId())
                        .header("Authorization", "Bearer " + OWNER_TOKEN))
                .andExpect(status().isNoContent());

        // After the soft delete, both public surfaces stop exposing it.
        mockMvc.perform(get("/api/v1/business/{id}", business.getId()))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/search/services").param("location", "Timisoara"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.length()").value(0));

        Business saved = businessRepository.findById(business.getId()).orElseThrow();
        assertThat(saved.isActive()).isFalse();
    }
}
