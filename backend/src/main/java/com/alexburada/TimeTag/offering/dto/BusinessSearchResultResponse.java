package com.alexburada.TimeTag.offering.dto;

import com.alexburada.TimeTag.business.dto.BusinessSummaryResponse;

import java.util.List;

/**
 * One row of a service search: a business and the services it offers that matched the query.
 */
public record BusinessSearchResultResponse(
        BusinessSummaryResponse business,
        List<ServiceResponse> matchingServices
) {}
