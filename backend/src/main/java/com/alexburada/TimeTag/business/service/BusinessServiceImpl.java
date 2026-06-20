package com.alexburada.TimeTag.business.service;

import com.alexburada.TimeTag.business.dto.BusinessRegistrationRequest;
import com.alexburada.TimeTag.business.dto.BusinessResponse;
import com.alexburada.TimeTag.business.dto.BusinessSummaryResponse;
import com.alexburada.TimeTag.business.dto.BusinessUpdateRequest;
import com.alexburada.TimeTag.business.mapper.BusinessMapper;
import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.business.repository.BusinessRepository;
import com.alexburada.TimeTag.exception.BusinessAlreadyExistsException;
import com.alexburada.TimeTag.exception.BusinessNotFoundException;
import com.alexburada.TimeTag.exception.BusinessOwnershipException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BusinessServiceImpl implements BusinessService {

    private final BusinessRepository businessRepository;
    private final BusinessMapper businessMapper;

    @Override
    public BusinessResponse registerBusiness(BusinessRegistrationRequest request, String ownerEmail) {
        if (businessRepository.existsByPrimaryEmail(request.primaryEmail())) {
            throw new BusinessAlreadyExistsException(
                    "A business with email '" + request.primaryEmail() + "' is already registered."
            );
        }

        Business business = businessMapper.toEntity(request, ownerEmail);
        Business saved = businessRepository.save(business);
        return businessMapper.toResponse(saved);
    }

    @Override
    public List<BusinessResponse> getBusinessesByOwner(String ownerEmail) {
        return businessRepository.findByOwnerEmail(ownerEmail)
                .stream()
                .map(businessMapper::toResponse)
                .toList();
    }

    @Override
    public BusinessResponse updateBusiness(UUID id, String requesterEmail, BusinessUpdateRequest request) {
        Business business = businessRepository.findById(id)
                .orElseThrow(() -> new BusinessNotFoundException(
                        "Business with id '" + id + "' not found."
                ));

        if (!business.getOwnerEmail().equalsIgnoreCase(requesterEmail)) {
            throw new BusinessOwnershipException(
                    "You do not have permission to update this business."
            );
        }

        // If primaryEmail changed, ensure it's not taken by another business
        if (!business.getPrimaryEmail().equalsIgnoreCase(request.primaryEmail())
                && businessRepository.existsByPrimaryEmail(request.primaryEmail())) {
            throw new BusinessAlreadyExistsException(
                    "A business with email '" + request.primaryEmail() + "' is already registered."
            );
        }

        businessMapper.applyUpdate(request, business);
        Business saved = businessRepository.save(business);
        return businessMapper.toResponse(saved);
    }

    @Override
    public BusinessSummaryResponse getBusinessSummary(UUID id) {
        Business business = businessRepository.findById(id)
                .orElseThrow(() -> new BusinessNotFoundException(
                        "Business with id '" + id + "' not found."));
        return businessMapper.toSummary(business);
    }

    @Override
    public void deleteBusiness(UUID id, String requesterEmail) {
        Business business = businessRepository.findById(id)
                .orElseThrow(() -> new BusinessNotFoundException(
                        "Business with id '" + id + "' not found."
                ));

        if (!business.getOwnerEmail().equalsIgnoreCase(requesterEmail)) {
            throw new BusinessOwnershipException(
                    "You do not have permission to delete this business."
            );
        }

        businessRepository.delete(business);
    }
}
