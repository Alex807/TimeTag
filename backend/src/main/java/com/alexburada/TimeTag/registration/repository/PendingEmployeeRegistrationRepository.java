package com.alexburada.TimeTag.registration.repository;

import com.alexburada.TimeTag.registration.entity.PendingEmployeeRegistration;
import com.alexburada.TimeTag.registration.enums.RegistrationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface PendingEmployeeRegistrationRepository extends JpaRepository<PendingEmployeeRegistration, UUID> {

    List<PendingEmployeeRegistration> findByBusinessId(UUID businessId);

    List<PendingEmployeeRegistration> findByBusinessIdAndStatus(UUID businessId, RegistrationStatus status);

    List<PendingEmployeeRegistration> findByIdInAndBusinessId(List<UUID> ids, UUID businessId);

    boolean existsByBusinessIdAndEmployeeEmailIgnoreCaseAndStatus(UUID businessId, String employeeEmail,
                                                                  RegistrationStatus status);
}

