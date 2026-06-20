package com.alexburada.TimeTag.location;

import com.alexburada.TimeTag.location.service.LocationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for the in-memory locality matcher. Loads the real bundled GeoNames dataset (on the
 * classpath) and asserts the matching/ranking rules.
 */
class LocationServiceTest {

    private LocationServiceImpl locationService;

    @BeforeEach
    void setUp() {
        locationService = new LocationServiceImpl();
        locationService.load(); // normally @PostConstruct; called directly outside Spring
    }

    @Test
    void search_blankOrNull_returnsEmpty() {
        assertThat(locationService.search(null)).isEmpty();
        assertThat(locationService.search("   ")).isEmpty();
    }

    @Test
    void search_prefix_returnsMatchMostPopulousFirst() {
        List<String> result = locationService.search("clu");
        assertThat(result).contains("Cluj-Napoca");
        assertThat(result.get(0)).isEqualTo("Cluj-Napoca");
    }

    @Test
    void search_isDiacriticInsensitive() {
        assertThat(locationService.search("iasi")).contains("Iași");
        assertThat(locationService.search("timisoara")).contains("Timișoara");
    }

    @Test
    void search_ranksByPopulation() {
        // Many localities start with "b"; the most populous is the capital.
        assertThat(locationService.search("b").get(0)).isEqualTo("București");
    }

    @Test
    void search_prefixMatchesBeforeSubstringMatches() {
        // "tur": "Turda" is a prefix match; "Drobeta-Turnu Severin" only a substring match and is
        // more populous, yet the prefix match must still rank first.
        List<String> result = locationService.search("tur");
        assertThat(result).contains("Turda", "Drobeta-Turnu Severin");
        assertThat(result.indexOf("Turda")).isLessThan(result.indexOf("Drobeta-Turnu Severin"));
    }

    @Test
    void search_capsAtTenWithoutDuplicates() {
        List<String> result = locationService.search("a"); // very broad
        assertThat(result).hasSizeLessThanOrEqualTo(10);
        assertThat(result).doesNotHaveDuplicates();
    }
}
