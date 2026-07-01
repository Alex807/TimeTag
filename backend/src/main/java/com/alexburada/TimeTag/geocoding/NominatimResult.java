package com.alexburada.TimeTag.geocoding;

/**
 * The subset of a Nominatim search result we use. Nominatim returns lat/lon as strings; other fields
 * are ignored (Jackson skips unknown properties).
 */
record NominatimResult(String lat, String lon) {}
