package com.alexburada.TimeTag.registration.mapper;

import com.alexburada.TimeTag.registration.dto.EmployeeResponse;
import com.alexburada.TimeTag.registration.dto.PendingRegistrationResponse;
import com.alexburada.TimeTag.registration.dto.RegistrationTokenResponse;
import com.alexburada.TimeTag.registration.entity.Employee;
import com.alexburada.TimeTag.registration.entity.PendingEmployeeRegistration;
import com.alexburada.TimeTag.registration.entity.RegistrationToken;
import com.alexburada.TimeTag.registration.enums.RegistrationStatus;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class RegistrationMapper {

    public RegistrationTokenResponse toTokenResponse(RegistrationToken token) {
        return new RegistrationTokenResponse(
                token.getId(),
                token.getBusinessId(),
                token.getTokenValue(),
                token.getMaxUses(),
                token.getUsedCount(),
                token.isActive(),
                token.getCreatedAt()
        );
    }

    public PendingEmployeeRegistration toPendingEntity(UUID businessId, UUID tokenId,
                                                        String employeeName, String employeeImage,
                                                        String employeeEmail) {
        return PendingEmployeeRegistration.builder()
                .businessId(businessId)
                .registrationTokenId(tokenId)
                .employeeName(employeeName)
                .employeeImage(employeeImage)
                .employeeEmail(employeeEmail)
                .status(RegistrationStatus.PENDING)
                .build();
    }

    public PendingRegistrationResponse toPendingResponse(PendingEmployeeRegistration reg) {
        return new PendingRegistrationResponse(
                reg.getId(),
                reg.getBusinessId(),
                reg.getRegistrationTokenId(),
                reg.getEmployeeName(),
                reg.getEmployeeImage(),
                reg.getEmployeeEmail(),
                reg.getStatus(),
                reg.getCreatedAt(),
                reg.getUpdatedAt()
        );
    }

    public Employee toEmployeeEntity(PendingEmployeeRegistration reg) {
        return Employee.builder()
                .businessId(reg.getBusinessId())
                .pendingRegistrationId(reg.getId())
                .name(reg.getEmployeeName())
                .imageUrl(reg.getEmployeeImage())
                .email(reg.getEmployeeEmail())
                .build();
    }

    public EmployeeResponse toEmployeeResponse(Employee employee) {
        return new EmployeeResponse(
                employee.getId(),
                employee.getBusinessId(),
                employee.getName(),
                employee.getImageUrl(),
                employee.getEmail(),
                employee.getDescription(),
                employee.getCreatedAt()
        );
    }
}

