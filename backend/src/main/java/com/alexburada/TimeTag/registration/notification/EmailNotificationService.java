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

    private final EmailSender emailSender;

    /**
     * Notify the business owner that a new employee registration is awaiting approval.
     */
    public void notifyOwnerPendingRegistration(String ownerEmail, String businessName, String employeeName) {
        String subject = "Înregistrare nouă de angajat, în așteptarea aprobării";
        String body = """
                Bună, \n\n

                Angajatul '%s' a trimis o cerere de înregistrare pentru '%s' și așteaptă aprobarea ta. \n\n

                Numai bine, \n
                Echipa TimeTag""".formatted(employeeName, businessName);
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
        String subject = "Înregistrarea ta la " + businessName + " a fost aprobată";
        String body = """
                Bună, %s, \n

                Înregistrarea ta ca angajat la '%s' a fost aprobată. Bine ai venit în echipă! \n\n

                Numai bine, \n
                Echipa TimeTag""".formatted(employeeName, businessName);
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
        String subject = "Înregistrarea ta la " + businessName + " nu a fost aprobată";
        String body = """
                Bună, %s,  \n\n

                Din păcate, înregistrarea ta ca angajat la '%s' nu a fost aprobată. \n\n

                Numai bine, \n
                Echipa TimeTag""".formatted(employeeName, businessName);
        emailSender.send(new EmailMessage(employeeEmail, subject, body, null, null));
    }

    /**
     * Notify the client that their booking is confirmed.
     */
    public void notifyClientBookingConfirmed(String clientEmail, String businessName, String serviceName, Instant startTime) {
        if (clientEmail == null || clientEmail.isBlank()) {
            return;
        }
        String subject = "Programare confirmată la " + businessName;
        String body = """
                Bună, \n\n

                Programarea ta la '%s' din data de %s este confirmată. \n

                Numai bine, \n
                Echipa TimeTag""".formatted(serviceName, RO_DATE_TIME.format(startTime));
        emailSender.send(new EmailMessage(clientEmail, subject, body, null, null));
    }

    /**
     * Notify the client that their booking was cancelled.
     */
    public void notifyClientBookingCancelled(String clientEmail, String businessName, String serviceName, Instant startTime) {
        if (clientEmail == null || clientEmail.isBlank()) {
            return;
        }
        String subject = "Programare anulată la " + businessName;
        String body = """
                Bună, \n\n

                Programarea ta la '%s' din data de %s a fost anulată. \n\n

                Numai bine, \n
                Echipa TimeTag""".formatted(serviceName, RO_DATE_TIME.format(startTime));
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
        String who = (clientName == null || clientName.isBlank()) ? "Un client" : clientName;
        String subject = "Programare nouă: " + serviceName + " pe " + RO_DATE_TIME.format(startTime);
        String body = """
                Bună, %s, \n\n

                %s a făcut o programare la '%s' cu tine, ce începe la '%s', pe %s. \n\n

                Numai bine, \n
                Echipa TimeTag""".formatted(employeeName, who, serviceName, businessName, RO_DATE_TIME.format(startTime));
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
        String who = (clientName == null || clientName.isBlank()) ? "Un client" : clientName;
        String subject = "Programare anulată: " + serviceName + " pe " + RO_DATE_TIME.format(startTime);
        String body = """
                Bună, %s, \n\n

                %s a anulat programarea ta de la '%s', la '%s', de pe %s. \n\n

                Numai bine, \n
                Echipa TimeTag""".formatted(employeeName, who, serviceName, businessName, RO_DATE_TIME.format(startTime));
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
                %s \n\n

                Îți reamintim de programarea ta: \n
                  • Serviciu: %s \n
                  • Afacerea: %s \n
                  • Data: %s \n\n

                Dacă nu mai poți ajunge, te rugăm să anulezi din contul tău TimeTag. \n\n

                Numai bine, \n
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
        String subject = "Programare reprogramată la " + businessName;
        String body = """
                Bună, \n\n

                Programarea ta la '%s' a fost mutată de pe data %s pe %s. \n\n

                Numai bine, \n
                Echipa TimeTag""".formatted(serviceName, RO_DATE_TIME.format(previousStartTime), RO_DATE_TIME.format(newStartTime));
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
        String who = (clientName == null || clientName.isBlank()) ? "Un client" : clientName;
        String subject = "Programare reprogramată: " + serviceName + " pe " + RO_DATE_TIME.format(newStartTime);
        String body = """
                Bună, %s, \n\n\

                %s a mutat programarea de la '%s', la '%s', de pe %s pe %s. \n\n

                Numai bine, \n
                Echipa TimeTag""".formatted(employeeName, who, serviceName, businessName,
                        RO_DATE_TIME.format(previousStartTime), RO_DATE_TIME.format(newStartTime));
        emailSender.send(new EmailMessage(employeeEmail, subject, body, null, null));
    }
}
