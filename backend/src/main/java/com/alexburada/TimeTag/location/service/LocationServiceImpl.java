package com.alexburada.TimeTag.location.service;

import com.alexburada.TimeTag.location.model.Locality;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Locality autocomplete backed by a static GeoNames Romania dataset (CC BY 4.0) bundled on the
 * classpath. The file is small reference data, so it is parsed once at startup into an in-memory,
 * population-sorted list — no database table, no third-party API. After load the list is read-only,
 * so no synchronization is needed for concurrent searches.
 */
@Service
@Slf4j
public class LocationServiceImpl implements LocationService {

    private static final String DATASET = "geonames/ro_localities.csv";
    private static final int MAX_RESULTS = 10;

    private List<Locality> localities = List.of();

    @PostConstruct
    public void load() {
        List<Locality> loaded = new ArrayList<>();
        ClassPathResource resource = new ClassPathResource(DATASET);
        try (InputStream in = resource.getInputStream();
             BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                String[] parts = line.split(",");
                if (parts.length < 3) {
                    continue;
                }
                try {
                    // Format: name,asciiname,county,population (older rows omit county -> blank).
                    String name = parts[0].trim();
                    String asciiName = parts[1].trim();
                    boolean hasCounty = parts.length >= 4;
                    String county = hasCounty ? parts[2].trim() : "";
                    long population = Long.parseLong(parts[hasCounty ? 3 : 2].trim());
                    loaded.add(new Locality(name, asciiName, county, population));
                } catch (NumberFormatException ignored) {
                    // Skips the header row and any malformed line without failing startup.
                }
            }
        } catch (Exception e) {
            log.error("Failed to load locality dataset '{}' — location search will return nothing.", DATASET, e);
            return;
        }
        loaded.sort(Comparator.comparingLong(Locality::population).reversed());
        this.localities = List.copyOf(loaded);
        log.info("Loaded {} Romanian localities for location search.", localities.size());
    }

    @Override
    public List<String> search(String query) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        String needle = normalize(query);

        // Two passes over the population-ordered list, de-duplicating by display name: prefix
        // matches first (more relevant), then any remaining substring matches.
        Set<String> results = new LinkedHashSet<>();
        for (Locality l : localities) {
            if (normalize(l.asciiName()).startsWith(needle)) {
                results.add(l.name());
                if (results.size() >= MAX_RESULTS) {
                    return List.copyOf(results);
                }
            }
        }
        for (Locality l : localities) {
            if (normalize(l.asciiName()).contains(needle)) {
                results.add(l.name());
                if (results.size() >= MAX_RESULTS) {
                    break;
                }
            }
        }
        return List.copyOf(results);
    }

    @Override
    public Optional<String> countyOf(String cityName) {
        if (cityName == null || cityName.isBlank()) {
            return Optional.empty();
        }
        String needle = normalize(cityName);
        return localities.stream()
                .filter(l -> normalize(l.name()).equals(needle) || normalize(l.asciiName()).equals(needle))
                .map(Locality::county)
                .filter(c -> c != null && !c.isBlank())
                .findFirst();
    }

    /**
     * Lowercases and strips diacritics so a query like "iasi" matches "Iași". GeoNames asciiName
     * values are already de-accented, so normalizing both sides makes the comparison symmetric.
     */
    private static String normalize(String text) {
        String lower = text.trim().toLowerCase();
        String stripped = Normalizer.normalize(lower, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        // Romanian comma-below ș/ț are not always decomposed by NFD, so map them explicitly.
        return stripped.replace('ș', 's').replace('ț', 't').replace('ş', 's').replace('ţ', 't');
    }
}
