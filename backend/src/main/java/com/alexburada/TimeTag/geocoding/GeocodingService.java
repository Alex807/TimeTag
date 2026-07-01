package com.alexburada.TimeTag.geocoding;

import java.util.Optional;

/**
 * Turns a free-text address into coordinates. Best-effort: returns empty when nothing matches or the
 * lookup fails, so callers can proceed without coordinates rather than failing.
 */
public interface GeocodingService {

    Optional<GeoLocation> geocode(String query);
}
