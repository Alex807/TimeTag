package com.alexburada.TimeTag.appointment.service;

import com.alexburada.TimeTag.appointment.dto.ReminderResponse;
import com.alexburada.TimeTag.appointment.entity.Appointment;
import com.alexburada.TimeTag.appointment.enums.AppointmentStatus;
import com.alexburada.TimeTag.appointment.repository.AppointmentRepository;
import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.exception.AppointmentAccessException;
import com.alexburada.TimeTag.exception.AppointmentNotFoundException;
import com.alexburada.TimeTag.exception.AppointmentNotRemindableException;
import com.alexburada.TimeTag.registration.entity.Employee;
import com.alexburada.TimeTag.registration.notification.EmailNotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

/**
 * Sends a client an email reminder for one of their upcoming appointments. Split out of the
 * employee dashboard service so the appointment-side rules (status/timing, who owns it, what the
 * email says) live in the appointment package; the dashboard only checks that {@code employeeId}
 * belongs to the signed-in user before delegating here.
 */
@Service
@RequiredArgsConstructor
public class AppointmentReminderServiceImpl implements AppointmentReminderService {

    private final AppointmentRepository appointmentRepository;
    private final EmailNotificationService emailNotificationService;
    private final Clock clock;

    @Override
    @Transactional
    public ReminderResponse sendReminder(UUID employeeId, UUID appointmentId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new AppointmentNotFoundException(
                        "Appointment with id '" + appointmentId + "' not found."));

        Employee employee = appointment.getEmployee();
        if (!employee.getId().equals(employeeId)) {
            throw new AppointmentAccessException("You can only remind clients of your own appointments.");
        }
        if (appointment.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new AppointmentNotRemindableException("Only confirmed appointments can be reminded.");
        }
        if (!appointment.getStartTime().isAfter(Instant.now(clock))) {
            throw new AppointmentNotRemindableException("This appointment is already in the past.");
        }

        Business business = appointment.getBusiness();
        // The client replies to the employee; fall back to the business inbox if the employee has no email.
        String replyTo = StringUtils.hasText(employee.getEmail())
                ? employee.getEmail()
                : business.getPrimaryEmail();

        // Send first; only stamp reminderSentAt if delivery succeeded. A failed send throws
        // EmailDeliveryException, which rolls back this transaction and leaves the stamp null.
        emailNotificationService.notifyClientAppointmentReminder(
                appointment.getClientEmail(),
                appointment.getClientName(),
                business.getBusinessName(),
                appointment.getService().getName(),
                appointment.getStartTime(),
                employee.getName(),
                replyTo);

        Instant sentAt = Instant.now(clock);
        appointment.setReminderSentAt(sentAt);
        appointmentRepository.save(appointment);

        return new ReminderResponse(sentAt);
    }
}
