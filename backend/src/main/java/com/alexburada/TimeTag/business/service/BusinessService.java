package com.alexburada.TimeTag.business.service;

import com.alexburada.TimeTag.business.dto.BusinessRegistrationRequest;
import com.alexburada.TimeTag.business.dto.BusinessResponse;

public interface BusinessService {

    BusinessResponse registerBusiness(BusinessRegistrationRequest request);
}
