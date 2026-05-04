package com.alexburada.TimeTag.business.service;

import com.alexburada.TimeTag.business.dto.BusinessRegistrationRequest;
import com.alexburada.TimeTag.business.dto.BusinessResponse;
import com.alexburada.TimeTag.business.mapper.BusinessMapper;
import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.business.repository.BusinessRepository;
import com.alexburada.TimeTag.exception.BusinessAlreadyExistsException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class BusinessServiceImpl implements BusinessService {

    private final BusinessRepository businessRepository;
    private final BusinessMapper businessMapper;

    @Override
    public BusinessResponse registerBusiness(BusinessRegistrationRequest request) {
        if (businessRepository.existsByPrimaryEmail(request.primaryEmail())) {
            throw new BusinessAlreadyExistsException(
                    "A business with email '" + request.primaryEmail() + "' is already registered."
            );
        }

        Business business = businessMapper.toEntity(request);
        Business saved = businessRepository.save(business);
        return businessMapper.toResponse(saved);
    }
}
