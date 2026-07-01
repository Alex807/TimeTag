package com.alexburada.TimeTag.offering;

import com.alexburada.TimeTag.availability.entity.WorkingHours;
import com.alexburada.TimeTag.availability.repository.WorkingHoursRepository;
import com.alexburada.TimeTag.business.entity.Address;
import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.business.enums.BusinessCategory;
import com.alexburada.TimeTag.business.repository.BusinessRepository;
import com.alexburada.TimeTag.location.dto.LocationResponse;
import com.alexburada.TimeTag.offering.dto.CategoryResponse;
import com.alexburada.TimeTag.offering.entity.EmployeeService;
import com.alexburada.TimeTag.offering.entity.Service;
import com.alexburada.TimeTag.offering.enums.ServiceCategory;
import com.alexburada.TimeTag.offering.repository.EmployeeServiceRepository;
import com.alexburada.TimeTag.offering.repository.ServiceRepository;
import com.alexburada.TimeTag.registration.entity.Employee;
import com.alexburada.TimeTag.registration.repository.EmployeeRepository;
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
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Web-layer tests for the public client discovery surface: search (incl. location + working-hours
 * overlap), categories, locality autocomplete and service-name suggestions. All endpoints must work
 * WITHOUT an Authorization header.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
@RequiredArgsConstructor
class CatalogSearchIntegrationTest {

    // A Monday, matching the seeded working hours below.
    private static final String MONDAY = "2026-06-22";
    private static final String TUESDAY = "2026-06-23";

    private final MockMvc mockMvc;
    private final ObjectMapper objectMapper;
    private final BusinessRepository businessRepository;
    private final ServiceRepository serviceRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeServiceRepository employeeServiceRepository;
    private final WorkingHoursRepository workingHoursRepository;

    @MockitoBean
    private GoogleTokenVerifier googleTokenVerifier;

    private Business business;

    @BeforeEach
    void seed() {
        Address address = Address.builder()
                .streetName("Strada Memorandumului").streetNumber(10).city("Cluj-Napoca")
                .zipCode("400114").district("Cluj").build();
        business = businessRepository.save(Business.builder()
                .businessName("Cluj Cuts")
                .businessCategory(BusinessCategory.BEAUTY)
                .primaryEmail("contact@clujcuts.ro")
                .primaryPhoneNumber("0700000001")
                .physicalAddress(address)
                .ownerEmail("owner@example.com")
                .build());

        Service service = serviceRepository.save(Service.builder()
                .business(business)
                .name("Tuns barbati")
                .description("Men's haircut")
                .price(new BigDecimal("50.00"))
                .durationMinutes(30)
                .category(ServiceCategory.HAIR)
                .active(true)
                .build());

        Employee employee = employeeRepository.save(Employee.builder()
                .businessId(business.getId())
                .pendingRegistrationId(UUID.randomUUID())
                .name("Ana Pop")
                .email("ana@clujcuts.ro")
                .build());

        employeeServiceRepository.save(EmployeeService.builder()
                .employee(employee).service(service).build());

        // The only working block is Monday 09:00–17:00.
        workingHoursRepository.save(WorkingHours.builder()
                .employee(employee)
                .dayOfWeek(DayOfWeek.MONDAY)
                .startTime(LocalTime.of(9, 0))
                .endTime(LocalTime.of(17, 0))
                .build());
    }

    // ── Public access ─────────────────────────────────────────────────────────

    @Test
    void search_noAuthHeader_returnsResults() throws Exception {
        mockMvc.perform(get("/api/v1/search/services").param("q", "tuns"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.length()").value(1))
                .andExpect(jsonPath("$.results[0].business.businessName").value("Cluj Cuts"));
    }

    @Test
    void categories_anonymous_returnsAllWithLabels() throws Exception {
        String json = mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        CategoryResponse[] categories = objectMapper.readValue(json, CategoryResponse[].class);
        assertThat(categories).hasSize(ServiceCategory.values().length);
        assertThat(categories).contains(new CategoryResponse("HOME_SERVICES", "Home services"));
    }

    @Test
    void locations_prefix_returnsRankedAndAnonymous() throws Exception {
        String json = mockMvc.perform(get("/api/v1/locations").param("q", "clu"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        LocationResponse[] locations = objectMapper.readValue(json, LocationResponse[].class);
        assertThat(locations).isNotEmpty();
        assertThat(locations[0].name()).isEqualTo("Cluj-Napoca");
    }

    // ── Suggestions ───────────────────────────────────────────────────────────

    @Test
    void suggestions_matchByPrefixAndCategory() throws Exception {
        String hit = mockMvc.perform(get("/api/v1/services/suggestions")
                        .param("q", "tu").param("category", "HAIR"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(objectMapper.readValue(hit, String[].class)).contains("Tuns barbati");

        // Wrong category -> no suggestion.
        mockMvc.perform(get("/api/v1/services/suggestions").param("q", "tu").param("category", "DENTAL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    // ── Location filtering ──────────────────────────────────────────────────────

    @Test
    void search_locationExactMatch_isCaseInsensitive() throws Exception {
        mockMvc.perform(get("/api/v1/search/services").param("location", "cluj-napoca"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.length()").value(1));

        mockMvc.perform(get("/api/v1/search/services").param("location", "Bucuresti"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.length()").value(0));
    }

    @Test
    void search_cityWithNoBusinesses_widensToItsCounty() throws Exception {
        // "Turda" (Cluj county) has no business of its own, but "Cluj Cuts" (Cluj-Napoca) is in the
        // same county — the search widens to the county and flags it via widenedCounty.
        mockMvc.perform(get("/api/v1/search/services").param("location", "Turda"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.length()").value(1))
                .andExpect(jsonPath("$.results[0].business.businessName").value("Cluj Cuts"))
                .andExpect(jsonPath("$.widenedCounty").value("Cluj"));
    }

    // ── Free-text matching (name OR category) ────────────────────────────────────

    @Test
    void search_freeTextMatchingCategory_returnsServiceByCategory() throws Exception {
        // The seeded service is named "Tuns barbati" (category HAIR). Typing "hair" matches no NAME,
        // but it matches the HAIR category, so the service is still found.
        mockMvc.perform(get("/api/v1/search/services").param("q", "hair"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.length()").value(1))
                .andExpect(jsonPath("$.results[0].business.businessName").value("Cluj Cuts"));
    }

    @Test
    void search_freeTextMatchingNeitherNameNorCategory_returnsEmpty() throws Exception {
        // "massage" matches neither the name "Tuns barbati" nor the HAIR category.
        mockMvc.perform(get("/api/v1/search/services").param("q", "massage"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.length()").value(0));
    }

    // ── Working-hours overlap (the core time filter) ─────────────────────────────

    @Test
    void search_withinWorkingHours_includesBusiness() throws Exception {
        mockMvc.perform(get("/api/v1/search/services")
                        .param("date", MONDAY).param("from", "10:00").param("to", "11:00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.length()").value(1));
    }

    @Test
    void search_outsideWorkingHours_excludesBusiness() throws Exception {
        mockMvc.perform(get("/api/v1/search/services")
                        .param("date", MONDAY).param("from", "18:00").param("to", "19:00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.length()").value(0));
    }

    @Test
    void search_nonWorkingWeekday_excludesBusiness() throws Exception {
        mockMvc.perform(get("/api/v1/search/services")
                        .param("date", TUESDAY).param("from", "10:00").param("to", "11:00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.length()").value(0));
    }

    @Test
    void search_anyTime_ignoresWorkingHours() throws Exception {
        mockMvc.perform(get("/api/v1/search/services").param("q", "tuns"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.length()").value(1));
    }

    @Test
    void search_timeFilter_requiresAnEmployeeWhoOffersTheService() throws Exception {
        // A second business whose only employee works Monday but is NOT assigned to its service.
        Business other = businessRepository.save(Business.builder()
                .businessName("Unstaffed Studio")
                .businessCategory(BusinessCategory.BEAUTY)
                .primaryEmail("contact@unstaffed.ro")
                .primaryPhoneNumber("0700000002")
                .physicalAddress(Address.builder()
                        .streetName("Strada Noua").streetNumber(2).city("Cluj-Napoca")
                        .zipCode("400115").district("Cluj").build())
                .ownerEmail("owner2@example.com")
                .build());
        Service unstaffed = serviceRepository.save(Service.builder()
                .business(other).name("Vopsit par").price(new BigDecimal("120.00"))
                .durationMinutes(60).category(ServiceCategory.HAIR).active(true).build());
        Employee lonely = employeeRepository.save(Employee.builder()
                .businessId(other.getId()).pendingRegistrationId(UUID.randomUUID())
                .name("Dan Ene").email("dan@unstaffed.ro").build());
        workingHoursRepository.save(WorkingHours.builder()
                .employee(lonely).dayOfWeek(DayOfWeek.MONDAY)
                .startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(17, 0)).build());
        // Deliberately NO EmployeeService link between `lonely` and `unstaffed`.

        // Any-time search finds it...
        mockMvc.perform(get("/api/v1/search/services").param("q", "vopsit"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.length()").value(1));

        // ...but a time-windowed search excludes it (no assigned employee works then).
        mockMvc.perform(get("/api/v1/search/services")
                        .param("q", "vopsit").param("date", MONDAY).param("from", "10:00").param("to", "11:00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.length()").value(0));
    }
}
