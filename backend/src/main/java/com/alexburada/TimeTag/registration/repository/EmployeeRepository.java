package com.alexburada.TimeTag.registration.repository;

import com.alexburada.TimeTag.registration.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface EmployeeRepository extends JpaRepository<Employee, UUID> {

    List<Employee> findByBusinessId(UUID businessId);

    List<Employee> findByBusinessIdAndActiveTrue(UUID businessId);

    Optional<Employee> findByIdAndActiveTrue(UUID id);

    /** Active employee records for a person across all businesses (drives the employee dashboard). */
    List<Employee> findByEmailIgnoreCaseAndActiveTrue(String email);

    boolean existsByBusinessIdAndEmailIgnoreCase(UUID businessId, String email);

    boolean existsByEmailIgnoreCaseAndActiveTrue(String email);
}

