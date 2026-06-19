package com.alexburada.TimeTag.registration.service;

import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.business.repository.BusinessRepository;
import com.alexburada.TimeTag.exception.BusinessNotFoundException;
import com.alexburada.TimeTag.exception.BusinessOwnershipException;
import com.alexburada.TimeTag.registration.dto.EmployeeResponse;
import com.alexburada.TimeTag.registration.mapper.RegistrationMapper;
import com.alexburada.TimeTag.registration.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EmployeeDirectoryServiceImpl implements EmployeeDirectoryService {

    private final EmployeeRepository employeeRepository;
    private final BusinessRepository businessRepository;
    private final RegistrationMapper registrationMapper;

    @Override
    public List<EmployeeResponse> getEmployeesByBusiness(UUID businessId, String ownerEmail) {
        Business business = businessRepository.findById(businessId)
                .orElseThrow(() -> new BusinessNotFoundException(
                        "Business with id '" + businessId + "' not found."));

        if (!business.getOwnerEmail().equalsIgnoreCase(ownerEmail)) {
            throw new BusinessOwnershipException(
                    "You do not have permission to view this business's employees.");
        }

        return employeeRepository.findByBusinessId(businessId)
                .stream()
                .map(registrationMapper::toEmployeeResponse)
                .toList();
    }
}
