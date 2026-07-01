package com.alexburada.TimeTag.registration.service;

import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.business.repository.BusinessRepository;
import com.alexburada.TimeTag.exception.BusinessNotFoundException;
import com.alexburada.TimeTag.exception.BusinessOwnershipException;
import com.alexburada.TimeTag.exception.EmployeeNotFoundException;
import com.alexburada.TimeTag.registration.dto.EmployeeResponse;
import com.alexburada.TimeTag.registration.dto.UpdateEmployeeRequest;
import com.alexburada.TimeTag.registration.entity.Employee;
import com.alexburada.TimeTag.registration.mapper.RegistrationMapper;
import com.alexburada.TimeTag.registration.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

        return employeeRepository.findByBusinessIdAndActiveTrue(businessId)
                .stream()
                .map(registrationMapper::toEmployeeResponse)
                .toList();
    }

    @Override
    public EmployeeResponse updateEmployee(UUID employeeId, String ownerEmail, UpdateEmployeeRequest request) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new EmployeeNotFoundException(
                        "Employee with id '" + employeeId + "' not found."));

        Business business = businessRepository.findById(employee.getBusinessId())
                .orElseThrow(() -> new BusinessNotFoundException(
                        "Business with id '" + employee.getBusinessId() + "' not found."));

        if (!business.getOwnerEmail().equalsIgnoreCase(ownerEmail)) {
            throw new BusinessOwnershipException(
                    "You do not have permission to manage this employee.");
        }

        employee.setDescription(request.description());
        return registrationMapper.toEmployeeResponse(employeeRepository.save(employee));
    }

    @Override
    @Transactional
    public void deactivateEmployee(UUID employeeId, String ownerEmail) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new EmployeeNotFoundException(
                        "Employee with id '" + employeeId + "' not found."));

        Business business = businessRepository.findById(employee.getBusinessId())
                .orElseThrow(() -> new BusinessNotFoundException(
                        "Business with id '" + employee.getBusinessId() + "' not found."));

        if (!business.getOwnerEmail().equalsIgnoreCase(ownerEmail)) {
            throw new BusinessOwnershipException(
                    "You do not have permission to manage this employee.");
        }

        // Soft delete: keep the row (and its appointment history) but mark it inactive, so the employee
        // drops out of the directory, discovery, booking and role derivation. Existing appointments stay;
        // the client sees a "professional removed" flag on theirs.
        employee.setActive(false);
        employeeRepository.save(employee);
    }
}
