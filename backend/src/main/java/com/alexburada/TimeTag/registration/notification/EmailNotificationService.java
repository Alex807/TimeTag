package com.alexburada.TimeTag.registration.notification;

import com.alexburada.TimeTag.email.EmailMessage;
import com.alexburada.TimeTag.email.EmailSender;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Builds the app's outgoing emails (subjects/bodies) and hands them to the {@link EmailSender}.
 * The active sender is chosen by {@code timetag.email.provider}: {@code log} (default) just logs
 * the message, {@code smtp} sends it for real — so the same call sites work in dev/CI and in a
 * live demo with no code change.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class EmailNotificationService {

    /** Single fixed business timezone, matching the rest of the app. */
    private static final ZoneId ZONE = ZoneId.of("Europe/Bucharest");

    /** Romanian, human-friendly rendering of an appointment time (e.g. "3 iulie 2026, 14:30"). */
    private static final DateTimeFormatter RO_DATE_TIME =
            DateTimeFormatter.ofPattern("d MMMM yyyy, HH:mm", Locale.of("ro")).withZone(ZONE);

    /** English rendering of an appointment time, for the staff-facing notifications below. */
    private static final DateTimeFormatter EN_DATE_TIME =
            DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH).withZone(ZONE);

    private final EmailSender emailSender;

    /**
     * Notify the business owner that a new employee registration is awaiting approval.
     */
    public void notifyOwnerPendingRegistration(String ownerEmail, String businessName, String employeeName) {
        String subject = "New employee registration pending approval";
        String body = "Employee '" + employeeName + "' has submitted a registration for '"
                + businessName + "' and is awaiting your approval.";
        emailSender.send(new EmailMessage(ownerEmail, subject, body, null, null));
    }

    /**
     * Notify the employee that their registration has been approved.
     */
    public void notifyEmployeeApproved(String employeeEmail, String employeeName, String businessName) {
        if (employeeEmail == null || employeeEmail.isBlank()) {
            log.debug("[EMAIL] Approval notification skipped – no email provided for employee '{}'", employeeName);
            return;
        }
        String subject = "Your registration at " + businessName + " has been approved";
        String body = "Hi " + employeeName + ", your employee registration at '" + businessName
                + "' has been approved. Welcome aboard!";
        emailSender.send(new EmailMessage(employeeEmail, subject, body, null, null));
    }

    /**
     * Notify the employee that their registration has been rejected.
     */
    public void notifyEmployeeRejected(String employeeEmail, String employeeName, String businessName) {
        if (employeeEmail == null || employeeEmail.isBlank()) {
            log.debug("[EMAIL] Rejection notification skipped – no email provided for employee '{}'", employeeName);
            return;
        }
        String subject = "Your registration at " + businessName + " was not approved";
        String body = "Hi " + employeeName + ", unfortunately your employee registration at '"
                + businessName + "' was not approved.";
        emailSender.send(new EmailMessage(employeeEmail, subject, body, null, null));
    }

    /**
     * Notify the client that their booking is confirmed.
     */
    public void notifyClientBookingConfirmed(String clientEmail, String businessName, String serviceName, Instant startTime) {
        if (clientEmail == null || clientEmail.isBlank()) {
            return;
        }
        String subject = "Booking confirmed at " + businessName;
        String body = "Your '" + serviceName + "' on " + startTime + " is confirmed.";
        emailSender.send(new EmailMessage(clientEmail, subject, body, null, null));
    }

    /**
     * Notify the client that their booking was cancelled.
     */
    public void notifyClientBookingCancelled(String clientEmail, String businessName, String serviceName, Instant startTime) {
        if (clientEmail == null || clientEmail.isBlank()) {
            return;
        }
        String subject = "Booking cancelled at " + businessName;
        String body = "Your '" + serviceName + "' on " + startTime + " was cancelled.";
        emailSender.send(new EmailMessage(clientEmail, subject, body, null, null));
    }

    /**
     * Notify the assigned employee that a client just booked one of their slots. Skipped silently if
     * the employee has no email on file (some are registered without one).
     */
    public void notifyEmployeeBooked(String employeeEmail, String employeeName, String clientName,
                                     String serviceName, Instant startTime, String businessName) {
        if (employeeEmail == null || employeeEmail.isBlank()) {
            return;
        }
        String who = (clientName == null || clientName.isBlank()) ? "A client" : clientName;
        String subject = "New booking: " + serviceName + " on " + EN_DATE_TIME.format(startTime);
        String body = "Hi " + employeeName + ", " + who + " booked '" + serviceName + "' with you at '"
                + businessName + "' on " + EN_DATE_TIME.format(startTime) + " (Romania time).";
        emailSender.send(new EmailMessage(employeeEmail, subject, body, null, null));
    }

    /**
     * Notify the assigned employee that a client cancelled one of their appointments. Skipped
     * silently if the employee has no email on file.
     */
    public void notifyEmployeeCancelled(String employeeEmail, String employeeName, String clientName,
                                        String serviceName, Instant startTime, String businessName) {
        if (employeeEmail == null || employeeEmail.isBlank()) {
            return;
        }
        String who = (clientName == null || clientName.isBlank()) ? "A client" : clientName;
        String subject = "Cancelled: " + serviceName + " on " + EN_DATE_TIME.format(startTime);
        String body = "Hi " + employeeName + ", " + who + " cancelled their '" + serviceName + "' at '"
                + businessName + "' on " + EN_DATE_TIME.format(startTime) + " (Romania time).";
        emailSender.send(new EmailMessage(employeeEmail, subject, body, null, null));
    }

    /**
     * Remind the client of an upcoming appointment (Romanian, plain text). The employee who owns the
     * appointment is shown as the sender's display name and set as Reply-To, so the client can reply
     * straight to them (the actual From stays the configured account). Triggered manually by the
     * employee from their dashboard.
     */
    public void notifyClientAppointmentReminder(String clientEmail, String clientName, String businessName,
                                                String serviceName, Instant startTime,
                                                String employeeName, String replyToEmail) {
        if (clientEmail == null || clientEmail.isBlank()) {
            return;
        }
        boolean hasEmployee = employeeName != null && !employeeName.isBlank();
        String greeting = (clientName == null || clientName.isBlank()) ? "Bună," : "Bună, " + clientName + ",";
        String signature = hasEmployee ? employeeName + ", " + businessName : "Echipa " + businessName;
        String fromName = hasEmployee ? employeeName + " · " + businessName : businessName;

        String subject = "Reminder: programarea ta la " + serviceName + ", " + businessName;
        String body = """
                %s

                Îți reamintim de programarea ta:
                  • Serviciu: %s
                  • Afacerea: %s
                  • Data: %s (ora României)

                Dacă nu mai poți ajunge, te rugăm să anulezi din contul tău TimeTag.

                Numai bine,
                %s""".formatted(greeting, serviceName, businessName, RO_DATE_TIME.format(startTime), signature);

        emailSender.send(new EmailMessage(clientEmail, subject, body, replyToEmail, fromName));
    }

    /**
     * Notify the client that their booking was moved to a new time.
     */
    public void notifyClientBookingRescheduled(String clientEmail, String businessName, String serviceName,
                                               Instant previousStartTime, Instant newStartTime) {
        if (clientEmail == null || clientEmail.isBlank()) {
            return;
        }
        String subject = "Booking rescheduled at " + businessName;
        String body = "Your '" + serviceName + "' has been moved from " + EN_DATE_TIME.format(previousStartTime)
                + " to " + EN_DATE_TIME.format(newStartTime) + " (Romania time).";
        emailSender.send(new EmailMessage(clientEmail, subject, body, null, null));
    }

    /**
     * Notify the assigned employee that a client's appointment was moved to a new time. Skipped
     * silently if the employee has no email on file.
     */
    public void notifyEmployeeRescheduled(String employeeEmail, String employeeName, String clientName,
                                          String serviceName, Instant previousStartTime, Instant newStartTime,
                                          String businessName) {
        if (employeeEmail == null || employeeEmail.isBlank()) {
            return;
        }
        String who = (clientName == null || clientName.isBlank()) ? "A client" : clientName;
        String subject = "Rescheduled: " + serviceName + " on " + EN_DATE_TIME.format(newStartTime);
        String body = "Hi " + employeeName + ", " + who + "'s '" + serviceName + "' at '" + businessName
                + "' was moved from " + EN_DATE_TIME.format(previousStartTime) + " to "
                + EN_DATE_TIME.format(newStartTime) + " (Romania time).";
        emailSender.send(new EmailMessage(employeeEmail, subject, body, null, null));
    }
}
