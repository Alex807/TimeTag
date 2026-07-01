package com.alexburada.TimeTag.geocoding;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Geocoding config bound from {@code timetag.geocoding}. Defaults target Nominatim, OpenStreetMap's
 * free geocoder (no API key, no billing). Nominatim's usage policy asks for a descriptive
 * {@code userAgent} identifying the app and at most ~1 request/second — business registration
 * frequency respects that easily.
 */
@Component
@ConfigurationProperties(prefix = "timetag.geocoding")
@Getter
@Setter
public class GeocodingProperties {

    private String baseUrl = "https://nominatim.openstreetmap.org";

    private String userAgent = "TimeTag/1.0";
}
