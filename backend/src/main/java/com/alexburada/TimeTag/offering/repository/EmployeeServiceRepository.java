package com.alexburada.TimeTag.offering.repository;

import com.alexburada.TimeTag.offering.entity.EmployeeService;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface EmployeeServiceRepository extends JpaRepository<EmployeeService, UUID> {

    boolean existsByEmployee_IdAndService_Id(UUID employeeId, UUID serviceId);

    void deleteByEmployee_IdAndService_Id(UUID employeeId, UUID serviceId);

    /**
     * Assignments for a service with the employee eagerly fetched, so the mapper can read each
     * employee's name/image without triggering an N+1 query.
     */
    @Query("select es from EmployeeService es join fetch es.employee e where es.service.id = :serviceId and e.active = true")
    List<EmployeeService> findWithEmployeeByServiceId(UUID serviceId);
}
