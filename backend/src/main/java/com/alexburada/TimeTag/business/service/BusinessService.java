package com.alexburada.TimeTag.business.service;

import com.alexburada.TimeTag.business.dto.BusinessRegistrationRequest;
import com.alexburada.TimeTag.business.dto.BusinessResponse;
import com.alexburada.TimeTag.business.dto.BusinessSummaryResponse;
import com.alexburada.TimeTag.business.dto.BusinessUpdateRequest;

import java.util.List;
import java.util.UUID;

public interface BusinessService {

    BusinessResponse registerBusiness(BusinessRegistrationRequest request, String ownerEmail);

    List<BusinessResponse> getBusinessesByOwner(String ownerEmail);

    BusinessResponse updateBusiness(UUID id, String requesterEmail, BusinessUpdateRequest request);

    void deleteBusiness(UUID id, String requesterEmail);

    /** Public-facing business profile for clients (no ownership check). */
    BusinessSummaryResponse getBusinessSummary(UUID id);
}
