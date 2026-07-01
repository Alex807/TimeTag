package com.alexburada.TimeTag.appointment.service;

import com.alexburada.TimeTag.appointment.dto.AppointmentResponse;
import com.alexburada.TimeTag.appointment.dto.CreateAppointmentRequest;
import com.alexburada.TimeTag.appointment.dto.OwnerAppointmentResponse;
import com.alexburada.TimeTag.appointment.entity.Appointment;
import com.alexburada.TimeTag.appointment.enums.AppointmentStatus;
import com.alexburada.TimeTag.appointment.mapper.AppointmentMapper;
import com.alexburada.TimeTag.appointment.repository.AppointmentRepository;
import com.alexburada.TimeTag.availability.dto.AvailableSlotsResponse;
import com.alexburada.TimeTag.availability.service.SlotService;
import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.business.repository.BusinessRepository;
import com.alexburada.TimeTag.exception.AppointmentAccessException;
import com.alexburada.TimeTag.exception.AppointmentNotCancellableException;
import com.alexburada.TimeTag.exception.AppointmentNotFoundException;
import com.alexburada.TimeTag.exception.BusinessNotFoundException;
import com.alexburada.TimeTag.exception.BusinessOwnershipException;
import com.alexburada.TimeTag.exception.ClientScheduleConflictException;
import com.alexburada.TimeTag.exception.EmployeeNotFoundException;
import com.alexburada.TimeTag.exception.ServiceNotFoundException;
import com.alexburada.TimeTag.exception.SlotUnavailableException;
import com.alexburada.TimeTag.offering.entity.Service;
import com.alexburada.TimeTag.offering.repository.ServiceRepository;
import com.alexburada.TimeTag.registration.entity.Employee;
import com.alexburada.TimeTag.registration.notification.EmailNotificationService;
import com.alexburada.TimeTag.registration.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

// @Service is fully qualified to avoid a clash with the offering "Service" entity used here.
@org.springframework.stereotype.Service
@RequiredArgsConstructor
public class AppointmentServiceImpl implements AppointmentService {

    /** Single fixed business timezone (matches the slot engine). */
    private static final ZoneId ZONE = ZoneId.of("Europe/Bucharest");

    private final ServiceRepository serviceRepository;
    private final EmployeeRepository employeeRepository;
    private final AppointmentRepository appointmentRepository;
    private final SlotService slotService;
    private final AppointmentMapper appointmentMapper;
    private final BusinessRepository businessRepository;
    private final EmailNotificationService emailNotificationService;

    @Override
    @Transactional
    public AppointmentResponse createAppointment(CreateAppointmentRequest request, String clientEmail, String clientName) {
        Service service = serviceRepository.findByIdAndActiveTrue(request.serviceId())
                .orElseThrow(() -> new ServiceNotFoundException(
                        "Service with id '" + request.serviceId() + "' not found."));
        Employee employee = employeeRepository.findByIdAndActiveTrue(request.employeeId())
                .orElseThrow(() -> new EmployeeNotFoundException(
                        "Employee with id '" + request.employeeId() + "' not found."));

        Instant start = request.startTime();
        Instant end = start.plus(Duration.ofMinutes(service.getDurationMinutes()));

        // Employee-side guard: the requested start must still be a free slot for this employee.
        // Reusing the slot engine covers grid alignment, working hours, past times, employee
        // qualification, and the employee's own double-booking — all in one place.
        ensureSlotIsFree(request.serviceId(), request.employeeId(), start);

        // Client-side guard: the client must not already have a CONFIRMED appointment overlapping
        // this window — even at a different business.
        long clientOverlaps = appointmentRepository.countClientOverlapping(
                clientEmail, AppointmentStatus.CONFIRMED, start, end);
        if (clientOverlaps > 0) {
            throw new ClientScheduleConflictException("You already have an appointment during this time.");
        }

        Appointment appointment = appointmentMapper.toEntity(
                service, employee, clientEmail, clientName, start, end, request.notes());
        Appointment saved = appointmentRepository.save(appointment);

        emailNotificationService.notifyClientBookingConfirmed(
                clientEmail, service.getBusiness().getBusinessName(), service.getName(), start);

        return appointmentMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AppointmentResponse> getMyAppointments(String clientEmail) {
        return appointmentRepository.findByClientEmailIgnoreCaseOrderByStartTimeDesc(clientEmail)
                .stream()
                .map(appointmentMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public void cancelAppointment(UUID appointmentId, String clientEmail) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new AppointmentNotFoundException(
                        "Appointment with id '" + appointmentId + "' not found."));

        if (!appointment.getClientEmail().equalsIgnoreCase(clientEmail)) {
            throw new AppointmentAccessException("You can only cancel your own appointments.");
        }
        if (appointment.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new AppointmentNotCancellableException("Only confirmed appointments can be cancelled.");
        }

        // Cancelling frees the slot automatically: the slot engine only subtracts CONFIRMED ones.
        appointment.setStatus(AppointmentStatus.CANCELLED);
        appointmentRepository.save(appointment);

        emailNotificationService.notifyClientBookingCancelled(
                appointment.getClientEmail(),
                appointment.getBusiness().getBusinessName(),
                appointment.getService().getName(),
                appointment.getStartTime());
    }

    @Override
    @Transactional(readOnly = true)
    public List<OwnerAppointmentResponse> getEmployeeCalendar(UUID employeeId, String ownerEmail, LocalDate weekStart) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new EmployeeNotFoundException(
                        "Employee with id '" + employeeId + "' not found."));
        Business business = businessRepository.findById(employee.getBusinessId())
                .orElseThrow(() -> new BusinessNotFoundException(
                        "Business with id '" + employee.getBusinessId() + "' not found."));
        if (!business.getOwnerEmail().equalsIgnoreCase(ownerEmail)) {
            throw new BusinessOwnershipException(
                    "You do not have permission to view this employee's calendar.");
        }

        Instant from = weekStart.atStartOfDay(ZONE).toInstant();
        Instant to = weekStart.plusDays(7).atStartOfDay(ZONE).toInstant();

        return appointmentRepository
                .findCalendarAppointments(employeeId, AppointmentStatus.CONFIRMED, from, to)
                .stream()
                .map(appointmentMapper::toOwnerResponse)
                .toList();
    }

    private void ensureSlotIsFree(UUID serviceId, UUID employeeId, Instant start) {
        LocalDate date = start.atZone(ZONE).toLocalDate();
        // Pass a null client + the finest (15-min) grid here: booking only validates the EMPLOYEE's
        // availability, and any coarser slot the client picked is a subset of the 15-min grid, so it still
        // matches. The client's own schedule conflict is checked separately below (clearer error).
        AvailableSlotsResponse available = slotService.getAvailableSlots(serviceId, employeeId, date, null, 15);
        boolean free = available.employees().stream()
                .filter(employeeSlots -> employeeSlots.employeeId().equals(employeeId))
                .flatMap(employeeSlots -> employeeSlots.slots().stream())
                .anyMatch(slot -> slot.equals(start));
        if (!free) {
            throw new SlotUnavailableException("That time slot is no longer available.");
        }
    }
}
