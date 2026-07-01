package com.alexburada.TimeTag.offering.dto;

import java.util.List;

/**
 * The result of a client service search: the matching businesses (each grouped with the services
 * that matched) plus, when the searched city had no businesses and the search widened to that city's
 * county, the county we widened to ({@code null} otherwise). The UI uses {@code widenedCounty} to
 * show a "no businesses in {city} — showing the county instead" message.
 */
public record ServiceSearchResponse(
        List<BusinessSearchResultResponse> results,
        String widenedCounty
) {}
