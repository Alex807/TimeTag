package com.alexburada.TimeTag.geocoding;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Optional;

/**
 * Address → coordinates via Nominatim (OpenStreetMap). Free, no API key. Best-effort: any failure or
 * empty result returns {@link Optional#empty()} so callers (e.g. business registration) proceed
 * without coordinates instead of failing. The RestClient sends the required descriptive User-Agent.
 */
@Service
@Slf4j
public class GeocodingServiceImpl implements GeocodingService {

    private final RestClient restClient;

    public GeocodingServiceImpl(GeocodingProperties properties) {
        this.restClient = RestClient.builder()
                .baseUrl(properties.getBaseUrl())
                .defaultHeader(HttpHeaders.USER_AGENT, properties.getUserAgent())
                .build();
    }

    @Override
    public Optional<GeoLocation> geocode(String query) {
        if (query == null || query.isBlank()) {
            return Optional.empty();
        }
        try {
            NominatimResult[] results = restClient.get()
                    .uri(uriBuilder -> uriBuilder.path("/search")
                            .queryParam("q", query)
                            .queryParam("format", "json")
                            .queryParam("limit", 1)
                            .build())
                    .retrieve()
                    .body(NominatimResult[].class);

            if (results == null || results.length == 0) {
                return Optional.empty();
            }
            NominatimResult first = results[0];
            return Optional.of(new GeoLocation(
                    Double.parseDouble(first.lat()), Double.parseDouble(first.lon())));
        } catch (Exception e) {
            // Geocoding is best-effort — never fail the caller because the external lookup did.
            log.warn("Geocoding failed for query '{}': {}", query, e.getMessage());
            return Optional.empty();
        }
    }
}
