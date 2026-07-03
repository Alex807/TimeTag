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
import com.alexburada.TimeTag.exception.AppointmentNotReschedulableException;
import com.alexburada.TimeTag.exception.AppointmentNotFoundException;
import com.alexburada.TimeTag.exception.BusinessNotFoundException;
import com.alexburada.TimeTag.exception.BusinessOwnershipException;
import com.alexburada.TimeTag.exception.ClientScheduleConflictException;
import com.alexburada.TimeTag.exception.RescheduleTooLateException;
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

import java.time.Clock;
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

    /** A client may reschedule only while their appointment is still at least this many hours away. */
    private static final int CLIENT_RESCHEDULE_CUTOFF_HOURS = 6;

    private final ServiceRepository serviceRepository;
    private final EmployeeRepository employeeRepository;
    private final AppointmentRepository appointmentRepository;
    private final SlotService slotService;
    private final AppointmentMapper appointmentMapper;
    private final BusinessRepository businessRepository;
    private final EmailNotificationService emailNotificationService;
    private final Clock clock;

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
        ensureSlotIsFree(request.serviceId(), request.employeeId(), start, null);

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
        emailNotificationService.notifyEmployeeBooked(
                employee.getEmail(), employee.getName(), clientName,
                service.getName(), start, service.getBusiness().getBusinessName());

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
    @Transactional(readOnly = true)
    public AppointmentResponse getMyAppointment(UUID appointmentId, String clientEmail) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new AppointmentNotFoundException(
                        "Appointment with id '" + appointmentId + "' not found."));
        if (!appointment.getClientEmail().equalsIgnoreCase(clientEmail)) {
            throw new AppointmentAccessException("You can only view your own appointments.");
        }
        return appointmentMapper.toResponse(appointment);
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
        Employee employee = appointment.getEmployee();
        emailNotificationService.notifyEmployeeCancelled(
                employee.getEmail(), employee.getName(), appointment.getClientName(),
                appointment.getService().getName(), appointment.getStartTime(),
                appointment.getBusiness().getBusinessName());
    }

    @Override
    @Transactional
    public AppointmentResponse rescheduleAppointment(UUID appointmentId, Instant newStartTime, String clientEmail) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new AppointmentNotFoundException(
                        "Appointment with id '" + appointmentId + "' not found."));
        if (!appointment.getClientEmail().equalsIgnoreCase(clientEmail)) {
            throw new AppointmentAccessException("You can only reschedule your own appointments.");
        }
        ensureClientRescheduleWindow(appointment);
        return applyReschedule(appointment, newStartTime);
    }

    @Override
    @Transactional
    public AppointmentResponse rescheduleAppointmentAsOwner(UUID appointmentId, Instant newStartTime, String ownerEmail) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new AppointmentNotFoundException(
                        "Appointment with id '" + appointmentId + "' not found."));
        if (!appointment.getBusiness().getOwnerEmail().equalsIgnoreCase(ownerEmail)) {
            throw new BusinessOwnershipException("You do not have permission to reschedule this appointment.");
        }
        return applyReschedule(appointment, newStartTime);
    }

    /**
     * Client-only policy: a client may reschedule only while their appointment is still at least
     * {@link #CLIENT_RESCHEDULE_CUTOFF_HOURS} hours away. Non-CONFIRMED appointments are skipped here
     * (they are rejected later by {@link #applyReschedule} with a clearer error). Owners are not
     * subject to this window.
     */
    private void ensureClientRescheduleWindow(Appointment appointment) {
        if (appointment.getStatus() != AppointmentStatus.CONFIRMED) {
            return;
        }
        Instant cutoff = Instant.now(clock).plus(Duration.ofHours(CLIENT_RESCHEDULE_CUTOFF_HOURS));
        if (appointment.getStartTime().isBefore(cutoff)) {
            throw new RescheduleTooLateException(
                    "Appointments can only be rescheduled at least " + CLIENT_RESCHEDULE_CUTOFF_HOURS
                            + " hours in advance.");
        }
    }

    /**
     * Moves a CONFIRMED appointment to a new start time (same service + employee). The new time is
     * validated exactly like a fresh booking, except this appointment is excluded from the conflict
     * checks so it never blocks its own move. The reminder stamp is cleared so the automatic sweep
     * sends a fresh reminder for the new time.
     */
    private AppointmentResponse applyReschedule(Appointment appointment, Instant newStartTime) {
        if (appointment.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new AppointmentNotReschedulableException("Only confirmed appointments can be rescheduled.");
        }

        Service service = appointment.getService();
        UUID employeeId = appointment.getEmployee().getId();
        Instant previousStartTime = appointment.getStartTime(); // capture before the move, for the emails
        Instant newEnd = newStartTime.plus(Duration.ofMinutes(service.getDurationMinutes()));

        // The new time must still be a free slot for this employee (working hours, grid, past, breaks,
        // other bookings) — excluding this appointment's own current time.
        ensureSlotIsFree(service.getId(), employeeId, newStartTime, appointment.getId());

        // ...and the client must not already be booked elsewhere then (excluding this appointment).
        long clientOverlaps = appointmentRepository.countClientOverlappingExcluding(
                appointment.getClientEmail(), AppointmentStatus.CONFIRMED, newStartTime, newEnd, appointment.getId());
        if (clientOverlaps > 0) {
            throw new ClientScheduleConflictException("You already have an appointment during this time.");
        }

        appointment.setStartTime(newStartTime);
        appointment.setEndTime(newEnd);
        appointment.setReminderSentAt(null); // new time deserves a fresh reminder
        Appointment saved = appointmentRepository.save(appointment);

        emailNotificationService.notifyClientBookingRescheduled(
                appointment.getClientEmail(), service.getBusiness().getBusinessName(),
                service.getName(), previousStartTime, newStartTime);
        Employee employee = appointment.getEmployee();
        emailNotificationService.notifyEmployeeRescheduled(
                employee.getEmail(), employee.getName(), appointment.getClientName(),
                service.getName(), previousStartTime, newStartTime, service.getBusiness().getBusinessName());

        return appointmentMapper.toResponse(saved);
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

    private void ensureSlotIsFree(UUID serviceId, UUID employeeId, Instant start, UUID excludeAppointmentId) {
        LocalDate date = start.atZone(ZONE).toLocalDate();
        // Pass a null client + the finest (15-min) grid here: booking only validates the EMPLOYEE's
        // availability, and any coarser slot the client picked is a subset of the 15-min grid, so it still
        // matches. The client's own schedule conflict is checked separately below (clearer error).
        // excludeAppointmentId lets a reschedule ignore the very appointment being moved.
        AvailableSlotsResponse available = slotService.getAvailableSlots(serviceId, employeeId, date, null, 15, excludeAppointmentId);
        boolean free = available.employees().stream()
                .filter(employeeSlots -> employeeSlots.employeeId().equals(employeeId))
                .flatMap(employeeSlots -> employeeSlots.slots().stream())
                .anyMatch(slot -> slot.equals(start));
        if (!free) {
            throw new SlotUnavailableException("That time slot is no longer available.");
        }
    }
}
