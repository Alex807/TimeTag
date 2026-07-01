package com.alexburada.TimeTag.breaks.service;

import com.alexburada.TimeTag.appointment.enums.AppointmentStatus;
import com.alexburada.TimeTag.appointment.repository.AppointmentRepository;
import com.alexburada.TimeTag.breaks.dto.BreakResponse;
import com.alexburada.TimeTag.breaks.dto.CreateBreakRequest;
import com.alexburada.TimeTag.breaks.entity.BreakBlock;
import com.alexburada.TimeTag.breaks.mapper.BreakMapper;
import com.alexburada.TimeTag.breaks.repository.BreakBlockRepository;
import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.business.repository.BusinessRepository;
import com.alexburada.TimeTag.exception.BreakConflictException;
import com.alexburada.TimeTag.exception.BreakNotFoundException;
import com.alexburada.TimeTag.exception.BusinessNotFoundException;
import com.alexburada.TimeTag.exception.BusinessOwnershipException;
import com.alexburada.TimeTag.exception.EmployeeNotFoundException;
import com.alexburada.TimeTag.exception.InvalidBreakException;
import com.alexburada.TimeTag.registration.entity.Employee;
import com.alexburada.TimeTag.registration.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BreakServiceImpl implements BreakService {

    /** Single fixed business timezone (matches the slot engine and owner calendar). */
    private static final ZoneId ZONE = ZoneId.of("Europe/Bucharest");

    private final BreakBlockRepository breakBlockRepository;
    private final EmployeeRepository employeeRepository;
    private final BusinessRepository businessRepository;
    private final AppointmentRepository appointmentRepository;
    private final BreakMapper breakMapper;
    private final Clock clock;

    @Override
    @Transactional
    public BreakResponse createBreak(UUID employeeId, CreateBreakRequest request) {
        Employee employee = employeeRepository.findByIdAndActiveTrue(employeeId)
                .orElseThrow(() -> new EmployeeNotFoundException(
                        "Employee with id '" + employeeId + "' not found."));

        Instant start = request.startTime();
        Instant end = request.endTime();
        if (!start.isBefore(end)) {
            throw new InvalidBreakException("Break start must be before its end.");
        }
        if (!end.isAfter(clock.instant())) {
            throw new InvalidBreakException("A break cannot be entirely in the past.");
        }

        // Can't take a break over a client who already booked: half-open overlap with a CONFIRMED
        // appointment (existing.start < break.end AND existing.end > break.start).
        long conflicts = appointmentRepository.countByEmployee_IdAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
                employeeId, AppointmentStatus.CONFIRMED, end, start);
        if (conflicts > 0) {
            throw new BreakConflictException("This break overlaps a confirmed appointment.");
        }

        BreakBlock saved = breakBlockRepository.save(breakMapper.toEntity(employee, start, end, request.reason()));
        return breakMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BreakResponse> getBreaks(UUID employeeId, Instant from, Instant to) {
        return breakBlockRepository
                .findByEmployee_IdAndStartTimeLessThanAndEndTimeGreaterThanOrderByStartTime(employeeId, to, from)
                .stream()
                .map(breakMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BreakResponse> getEmployeeBreaksForOwner(UUID employeeId, String ownerEmail, LocalDate weekStart) {
        // Owner read-only view: verify the caller owns the employee's business, then reuse getBreaks.
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new EmployeeNotFoundException(
                        "Employee with id '" + employeeId + "' not found."));
        Business business = businessRepository.findById(employee.getBusinessId())
                .orElseThrow(() -> new BusinessNotFoundException(
                        "Business with id '" + employee.getBusinessId() + "' not found."));
        if (!business.getOwnerEmail().equalsIgnoreCase(ownerEmail)) {
            throw new BusinessOwnershipException(
                    "You do not have permission to view this employee's breaks.");
        }
        Instant from = weekStart.atStartOfDay(ZONE).toInstant();
        Instant to = weekStart.plusDays(7).atStartOfDay(ZONE).toInstant();
        return getBreaks(employeeId, from, to);
    }

    @Override
    @Transactional
    public void deleteBreak(UUID breakId, UUID employeeId) {
        // Missing break and "not your break" both surface as 404 so one employee can't probe another's.
        BreakBlock block = breakBlockRepository.findById(breakId)
                .filter(b -> b.getEmployee().getId().equals(employeeId))
                .orElseThrow(() -> new BreakNotFoundException(
                        "Break with id '" + breakId + "' not found."));
        breakBlockRepository.delete(block);
    }
}
