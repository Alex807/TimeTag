package com.alexburada.TimeTag.availability.service;

import com.alexburada.TimeTag.appointment.entity.Appointment;
import com.alexburada.TimeTag.appointment.enums.AppointmentStatus;
import com.alexburada.TimeTag.appointment.repository.AppointmentRepository;
import com.alexburada.TimeTag.availability.dto.AvailableSlotsResponse;
import com.alexburada.TimeTag.availability.dto.EmployeeSlots;
import com.alexburada.TimeTag.availability.entity.WorkingHours;
import com.alexburada.TimeTag.availability.repository.WorkingHoursRepository;
import com.alexburada.TimeTag.exception.EmployeeNotFoundException;
import com.alexburada.TimeTag.exception.EmployeeNotQualifiedException;
import com.alexburada.TimeTag.exception.ServiceNotFoundException;
import com.alexburada.TimeTag.offering.entity.EmployeeService;
import com.alexburada.TimeTag.offering.entity.Service;
import com.alexburada.TimeTag.offering.repository.EmployeeServiceRepository;
import com.alexburada.TimeTag.offering.repository.ServiceRepository;
import com.alexburada.TimeTag.registration.entity.Employee;
import com.alexburada.TimeTag.registration.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

// @Service is fully qualified to avoid a clash with the offering "Service" entity used here.
@org.springframework.stereotype.Service
@RequiredArgsConstructor
public class SlotServiceImpl implements SlotService {

    /** Single fixed business timezone for the whole app (Romania-focused). */
    private static final ZoneId ZONE = ZoneId.of("Europe/Bucharest");

    /** Candidate start times are generated on this grid (minutes). Change here to adjust spacing. */
    private static final int SLOT_GRANULARITY_MINUTES = 15;

    private final ServiceRepository serviceRepository;
    private final EmployeeServiceRepository employeeServiceRepository;
    private final EmployeeRepository employeeRepository;
    private final WorkingHoursRepository workingHoursRepository;
    private final AppointmentRepository appointmentRepository;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public AvailableSlotsResponse getAvailableSlots(UUID serviceId, UUID employeeId, LocalDate date) {
        Service service = serviceRepository.findByIdAndActiveTrue(serviceId)
                .orElseThrow(() -> new ServiceNotFoundException(
                        "Service with id '" + serviceId + "' not found."));

        int durationMinutes = service.getDurationMinutes();
        List<Employee> candidates = resolveCandidates(serviceId, employeeId);

        List<EmployeeSlots> employeeSlots = candidates.stream()
                .map(employee -> new EmployeeSlots(
                        employee.getId(),
                        employee.getName(),
                        computeSlots(employee.getId(), date, durationMinutes)))
                .toList();

        return new AvailableSlotsResponse(date, durationMinutes, employeeSlots);
    }

    /**
     * The employees to compute slots for: a single (qualified) employee when one is requested,
     * otherwise everyone assigned to the service.
     */
    private List<Employee> resolveCandidates(UUID serviceId, UUID employeeId) {
        if (employeeId != null) {
            if (!employeeServiceRepository.existsByEmployee_IdAndService_Id(employeeId, serviceId)) {
                throw new EmployeeNotQualifiedException(
                        "This employee does not perform the requested service.");
            }
            Employee employee = employeeRepository.findByIdAndActiveTrue(employeeId)
                    .orElseThrow(() -> new EmployeeNotFoundException(
                            "Employee with id '" + employeeId + "' not found."));
            return List.of(employee);
        }
        return employeeServiceRepository.findWithEmployeeByServiceId(serviceId)
                .stream()
                .map(EmployeeService::getEmployee)
                .toList();
    }

    /**
     * Free start times for one employee on the date: the working window stepped by the granularity,
     * keeping only slots that fit, are not in the past, and don't overlap a confirmed appointment.
     */
    private List<Instant> computeSlots(UUID employeeId, LocalDate date, int durationMinutes) {
        Optional<WorkingHours> workingHoursOpt =
                workingHoursRepository.findByEmployee_IdAndDayOfWeek(employeeId, date.getDayOfWeek());
        if (workingHoursOpt.isEmpty()) {
            return List.of(); // employee does not work that weekday
        }
        WorkingHours workingHours = workingHoursOpt.get();

        // Wall-clock hours on this specific date -> UTC instants (DST-correct via ZonedDateTime).
        Instant windowStart = date.atTime(workingHours.getStartTime()).atZone(ZONE).toInstant();
        Instant windowEnd = date.atTime(workingHours.getEndTime()).atZone(ZONE).toInstant();

        // Confirmed appointments for the employee on this calendar date.
        Instant dayStart = date.atStartOfDay(ZONE).toInstant();
        Instant dayEnd = date.plusDays(1).atStartOfDay(ZONE).toInstant();
        List<Appointment> existing = appointmentRepository
                .findByEmployee_IdAndStatusAndStartTimeGreaterThanEqualAndStartTimeLessThan(
                        employeeId, AppointmentStatus.CONFIRMED, dayStart, dayEnd);

        Instant now = clock.instant();
        Duration serviceDuration = Duration.ofMinutes(durationMinutes);
        Duration step = Duration.ofMinutes(SLOT_GRANULARITY_MINUTES);

        List<Instant> slots = new ArrayList<>();
        for (Instant start = windowStart;
             !start.plus(serviceDuration).isAfter(windowEnd); // start + duration <= windowEnd
             start = start.plus(step)) {
            Instant end = start.plus(serviceDuration);
            if (start.isBefore(now)) {
                continue; // no booking in the past
            }
            if (overlapsExisting(start, end, existing)) {
                continue;
            }
            slots.add(start);
        }
        return slots;
    }

    /**
     * Half-open interval overlap test: [start, end) vs each [appt.start, appt.end).
     * Back-to-back bookings (start == appt.end) do not count as overlapping.
     */
    private boolean overlapsExisting(Instant start, Instant end, List<Appointment> existing) {
        return existing.stream().anyMatch(appt ->
                start.isBefore(appt.getEndTime()) && appt.getStartTime().isBefore(end));
    }
}
