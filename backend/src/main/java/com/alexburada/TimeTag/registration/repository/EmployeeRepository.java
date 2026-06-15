package com.alexburada.TimeTag.registration.repository;

import com.alexburada.TimeTag.registration.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface EmployeeRepository extends JpaRepository<Employee, UUID> {

    List<Employee> findByBusinessId(UUID businessId);

    boolean existsByBusinessIdAndEmailIgnoreCase(UUID businessId, String email);

    boolean existsByEmailIgnoreCase(String email);
}

