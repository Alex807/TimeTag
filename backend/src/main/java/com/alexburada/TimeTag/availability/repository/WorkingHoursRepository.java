package com.alexburada.TimeTag.availability.repository;

import com.alexburada.TimeTag.availability.entity.WorkingHours;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface WorkingHoursRepository extends JpaRepository<WorkingHours, UUID> {

    List<WorkingHours> findByEmployee_Id(UUID employeeId);

    /** Used by the slot engine (Step 5) to find a given day's working block. */
    Optional<WorkingHours> findByEmployee_IdAndDayOfWeek(UUID employeeId, DayOfWeek dayOfWeek);

    void deleteByEmployee_Id(UUID employeeId);
}
