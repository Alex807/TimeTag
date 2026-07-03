package com.alexburada.TimeTag.business.service;

import com.alexburada.TimeTag.business.dto.BusinessRegistrationRequest;
import com.alexburada.TimeTag.business.dto.BusinessResponse;
import com.alexburada.TimeTag.business.dto.BusinessSummaryResponse;
import com.alexburada.TimeTag.business.dto.BusinessUpdateRequest;
import com.alexburada.TimeTag.business.mapper.BusinessMapper;
import com.alexburada.TimeTag.business.entity.Address;
import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.business.entity.Coordinates;
import com.alexburada.TimeTag.business.repository.BusinessRepository;
import com.alexburada.TimeTag.exception.BusinessAlreadyExistsException;
import com.alexburada.TimeTag.exception.BusinessNotFoundException;
import com.alexburada.TimeTag.exception.BusinessOwnershipException;
import com.alexburada.TimeTag.geocoding.GeocodingService;
import com.alexburada.TimeTag.offering.repository.ServiceRepository;
import com.alexburada.TimeTag.registration.entity.Employee;
import com.alexburada.TimeTag.registration.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BusinessServiceImpl implements BusinessService {

    private final BusinessRepository businessRepository;
    private final BusinessMapper businessMapper;
    private final EmployeeRepository employeeRepository;
    private final ServiceRepository serviceRepository;
    private final GeocodingService geocodingService;

    @Override
    public BusinessResponse registerBusiness(BusinessRegistrationRequest request, String ownerEmail) {
        if (businessRepository.existsByPrimaryEmail(request.primaryEmail())) {
            throw new BusinessAlreadyExistsException(
                    "A business with email '" + request.primaryEmail() + "' is already registered."
            );
        }

        Business business = businessMapper.toEntity(request, ownerEmail);
        applyGeocoding(business);
        Business saved = businessRepository.save(business);
        return businessMapper.toResponse(saved);
    }

    @Override
    public List<BusinessResponse> getBusinessesByOwner(String ownerEmail) {
        return businessRepository.findByOwnerEmailAndActiveTrue(ownerEmail)
                .stream()
                .map(businessMapper::toResponse)
                .toList();
    }

    @Override
    public BusinessResponse updateBusiness(UUID id, String requesterEmail, BusinessUpdateRequest request) {
        Business business = businessRepository.findByIdAndActiveTrue(id)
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
        applyGeocoding(business);
        Business saved = businessRepository.save(business);
        return businessMapper.toResponse(saved);
    }

    @Override
    public BusinessSummaryResponse getBusinessSummary(UUID id) {
        Business business = businessRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new BusinessNotFoundException(
                        "Business with id '" + id + "' not found."));
        return businessMapper.toSummary(business);
    }

    @Override
    @Transactional
    public void deleteBusiness(UUID id, String requesterEmail) {
        Business business = businessRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new BusinessNotFoundException(
                        "Business with id '" + id + "' not found."
                ));

        if (!business.getOwnerEmail().equalsIgnoreCase(requesterEmail)) {
            throw new BusinessOwnershipException(
                    "You do not have permission to delete this business."
            );
        }

        // Soft delete: keep the row (and its appointment history) but mark it inactive, cascading the
        // same to its employees and services. The business, its staff and its offerings then drop out
        // of discovery, booking and role derivation, while existing appointments are preserved.
        List<Employee> employees = employeeRepository.findByBusinessIdAndActiveTrue(id);
        employees.forEach(employee -> employee.setActive(false));
        employeeRepository.saveAll(employees);

        // var avoids importing the offering "Service" entity, which would clash with the @Service annotation.
        var services = serviceRepository.findByBusiness_IdAndActiveTrue(id);
        services.forEach(service -> service.setActive(false));
        serviceRepository.saveAll(services);

        business.setActive(false);
        businessRepository.save(business);
    }

    /**
     * Geocodes the business's address to coordinates (best-effort via OpenStreetMap) and stores them.
     * A failed lookup leaves coordinates null — the address still saves; the client map just isn't shown.
     */
    private void applyGeocoding(Business business) {
        Address address = business.getPhysicalAddress();
        String query = String.format("%s %d, %s, %s, Romania",
                address.getStreetName(), address.getStreetNumber(), address.getCity(), address.getDistrict());
        Coordinates coordinates = geocodingService.geocode(query)
                .map(location -> Coordinates.builder()
                        .latitude(location.latitude())
                        .longitude(location.longitude())
                        .build())
                .orElse(null);
        business.setCoordinates(coordinates);
    }
}
