package com.alexburada.TimeTag.breaks.repository;

import com.alexburada.TimeTag.breaks.entity.BreakBlock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface BreakBlockRepository extends JpaRepository<BreakBlock, UUID> {

    /**
     * An employee's breaks overlapping the half-open window {@code [from, to)}: a break is a hit when
     * {@code start < to AND end > from}. Note the parameter order mirrors that test — pass the window
     * end first, then its start. Used by the slot engine (one day) and the dashboard list (a week).
     */
    List<BreakBlock> findByEmployee_IdAndStartTimeLessThanAndEndTimeGreaterThanOrderByStartTime(
            UUID employeeId, Instant to, Instant from);
}
