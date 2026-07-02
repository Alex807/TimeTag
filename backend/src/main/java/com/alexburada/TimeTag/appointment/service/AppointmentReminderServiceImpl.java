package com.alexburada.TimeTag.appointment.service;

import com.alexburada.TimeTag.appointment.config.AppointmentJobProperties;
import com.alexburada.TimeTag.appointment.dto.ReminderResponse;
import com.alexburada.TimeTag.appointment.entity.Appointment;
import com.alexburada.TimeTag.appointment.enums.AppointmentStatus;
import com.alexburada.TimeTag.appointment.repository.AppointmentRepository;
import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.exception.AppointmentAccessException;
import com.alexburada.TimeTag.exception.AppointmentNotFoundException;
import com.alexburada.TimeTag.exception.AppointmentNotRemindableException;
import com.alexburada.TimeTag.exception.ReminderCooldownException;
import com.alexburada.TimeTag.registration.entity.Employee;
import com.alexburada.TimeTag.registration.notification.EmailNotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Sends a client an email reminder for one of their upcoming appointments, triggered manually by the
 * employee who owns it from their dashboard ({@link #sendReminder(UUID, UUID)}). The appointment-side
 * rules (status/timing, who owns it, the manual-resend cooldown, and what the email says) live here;
 * the dashboard only checks that {@code employeeId} belongs to the signed-in user before delegating.
 */
@Service
@RequiredArgsConstructor
public class AppointmentReminderServiceImpl implements AppointmentReminderService {

    private final AppointmentRepository appointmentRepository;
    private final EmailNotificationService emailNotificationService;
    private final AppointmentJobProperties jobProperties;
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
        Instant now = Instant.now(clock);
        if (!appointment.getStartTime().isAfter(now)) {
            throw new AppointmentNotRemindableException("This appointment is already in the past.");
        }
        // Manual-resend cooldown: block a repeat send until the configured gap since the last reminder
        // (manual or from the scheduled sweep) has elapsed, so a client can't be spammed. The scheduled
        // job never re-sends — it only picks appointments whose reminderSentAt is still null.
        Instant lastSent = appointment.getReminderSentAt();
        if (lastSent != null
                && lastSent.isAfter(now.minus(Duration.ofMinutes(jobProperties.getReminderCooldownMinutes())))) {
            throw new ReminderCooldownException("A reminder was sent recently. Please wait before resending.");
        }

        // Send first; only stamp reminderSentAt if delivery succeeded. A failed send throws
        // EmailDeliveryException, which rolls back this transaction and leaves the stamp null.
        Instant sentAt = sendReminderEmail(appointment);
        return new ReminderResponse(sentAt);
    }

    /**
     * Emails the client the reminder for one appointment and stamps it as reminded. The employee who
     * owns it is the sender identity (display name + Reply-To), falling back to the business inbox
     * when the employee has no email. Returns when it was sent; throws {@link EmailDeliveryException}
     * (before stamping) if delivery fails.
     */
    private Instant sendReminderEmail(Appointment appointment) {
        Business business = appointment.getBusiness();
        Employee employee = appointment.getEmployee();
        String replyTo = StringUtils.hasText(employee.getEmail())
                ? employee.getEmail()
                : business.getPrimaryEmail();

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
        return sentAt;
    }
}
