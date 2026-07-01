package com.alexburada.TimeTag.employee.service;

import com.alexburada.TimeTag.appointment.dto.OwnerAppointmentResponse;
import com.alexburada.TimeTag.appointment.dto.ReminderResponse;
import com.alexburada.TimeTag.appointment.enums.AppointmentStatus;
import com.alexburada.TimeTag.appointment.mapper.AppointmentMapper;
import com.alexburada.TimeTag.appointment.repository.AppointmentRepository;
import com.alexburada.TimeTag.appointment.service.AppointmentReminderService;
import com.alexburada.TimeTag.availability.dto.WorkingHoursResponse;
import com.alexburada.TimeTag.availability.entity.WorkingHours;
import com.alexburada.TimeTag.availability.mapper.WorkingHoursMapper;
import com.alexburada.TimeTag.availability.repository.WorkingHoursRepository;
import com.alexburada.TimeTag.breaks.dto.BreakResponse;
import com.alexburada.TimeTag.breaks.dto.CreateBreakRequest;
import com.alexburada.TimeTag.breaks.service.BreakService;
import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.business.repository.BusinessRepository;
import com.alexburada.TimeTag.employee.dto.EmployeeMembershipResponse;
import com.alexburada.TimeTag.exception.EmployeeAccessException;
import com.alexburada.TimeTag.exception.EmployeeNotFoundException;
import com.alexburada.TimeTag.registration.entity.Employee;
import com.alexburada.TimeTag.registration.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EmployeeSelfServiceImpl implements EmployeeSelfService {

    /** Single fixed business timezone (matches the slot engine and owner calendar). */
    private static final ZoneId ZONE = ZoneId.of("Europe/Bucharest");

    private final EmployeeRepository employeeRepository;
    private final BusinessRepository businessRepository;
    private final WorkingHoursRepository workingHoursRepository;
    private final WorkingHoursMapper workingHoursMapper;
    private final AppointmentRepository appointmentRepository;
    private final AppointmentMapper appointmentMapper;
    private final BreakService breakService;
    private final AppointmentReminderService appointmentReminderService;

    @Override
    @Transactional(readOnly = true)
    public List<EmployeeMembershipResponse> getMyMemberships(String email) {
        return employeeRepository.findByEmailIgnoreCaseAndActiveTrue(email).stream()
                .map(this::toMembership)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkingHoursResponse> getMyWorkingHours(String email, UUID employeeId) {
        verifyOwnership(email, employeeId);
        return workingHoursRepository.findByEmployee_Id(employeeId).stream()
                .sorted(Comparator.comparing(WorkingHours::getDayOfWeek))
                .map(workingHoursMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<OwnerAppointmentResponse> getMyAppointments(String email, UUID employeeId, LocalDate weekStart) {
        verifyOwnership(email, employeeId);
        Instant from = weekStart.atStartOfDay(ZONE).toInstant();
        Instant to = weekStart.plusDays(7).atStartOfDay(ZONE).toInstant();
        return appointmentRepository
                .findCalendarAppointments(employeeId, AppointmentStatus.CONFIRMED, from, to).stream()
                .map(appointmentMapper::toOwnerResponse)
                .toList();
    }

    @Override
    public ReminderResponse sendAppointmentReminder(String email, UUID employeeId, UUID appointmentId) {
        verifyOwnership(email, employeeId);
        return appointmentReminderService.sendReminder(employeeId, appointmentId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BreakResponse> getMyBreaks(String email, UUID employeeId, LocalDate weekStart) {
        verifyOwnership(email, employeeId);
        Instant from = weekStart.atStartOfDay(ZONE).toInstant();
        Instant to = weekStart.plusDays(7).atStartOfDay(ZONE).toInstant();
        return breakService.getBreaks(employeeId, from, to);
    }

    @Override
    public BreakResponse createMyBreak(String email, UUID employeeId, CreateBreakRequest request) {
        verifyOwnership(email, employeeId);
        return breakService.createBreak(employeeId, request);
    }

    @Override
    public void deleteMyBreak(String email, UUID employeeId, UUID breakId) {
        verifyOwnership(email, employeeId);
        breakService.deleteBreak(breakId, employeeId);
    }

    private EmployeeMembershipResponse toMembership(Employee e) {
        String businessName = businessRepository.findById(e.getBusinessId())
                .map(Business::getBusinessName)
                .orElse(null);
        return new EmployeeMembershipResponse(
                e.getId(), e.getBusinessId(), businessName, e.getName(), e.getImageUrl(), e.getDescription());
    }

    /**
     * Ensures {@code employeeId} is one of the caller's own active employee records. A removed/unknown
     * record is 404; a record that belongs to someone else is 403 — identity comes from the verified token.
     */
    private void verifyOwnership(String email, UUID employeeId) {
        Employee employee = employeeRepository.findByIdAndActiveTrue(employeeId)
                .orElseThrow(() -> new EmployeeNotFoundException(
                        "Employee with id '" + employeeId + "' not found."));
        if (!employee.getEmail().equalsIgnoreCase(email)) {
            throw new EmployeeAccessException("This employee record does not belong to you.");
        }
    }
}
