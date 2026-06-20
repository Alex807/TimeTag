package com.alexburada.TimeTag.registration.notification;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * Stub notification service. Wire up a real JavaMailSender here when email is configured.
 */
@Service
@Slf4j
public class EmailNotificationService {

    /**
     * Notify the business owner that a new employee registration is awaiting approval.
     */
    public void notifyOwnerPendingRegistration(String ownerEmail, String businessName, String employeeName) {
        log.info("[EMAIL] To: {} | Subject: New employee registration pending approval | " +
                        "Employee '{}' has submitted a registration for '{}' and is awaiting your approval.",
                ownerEmail, employeeName, businessName);
    }

    /**
     * Notify the employee that their registration has been approved.
     */
    public void notifyEmployeeApproved(String employeeEmail, String employeeName, String businessName) {
        if (employeeEmail == null || employeeEmail.isBlank()) {
            log.debug("[EMAIL] Approval notification skipped – no email provided for employee '{}'", employeeName);
            return;
        }
        log.info("[EMAIL] To: {} | Subject: Your registration at {} has been approved | " +
                        "Hi {}, your employee registration at '{}' has been approved. Welcome aboard!",
                employeeEmail, businessName, employeeName, businessName);
    }

    /**
     * Notify the employee that their registration has been rejected.
     */
    public void notifyEmployeeRejected(String employeeEmail, String employeeName, String businessName) {
        if (employeeEmail == null || employeeEmail.isBlank()) {
            log.debug("[EMAIL] Rejection notification skipped – no email provided for employee '{}'", employeeName);
            return;
        }
        log.info("[EMAIL] To: {} | Subject: Your registration at {} was not approved | " +
                        "Hi {}, unfortunately your employee registration at '{}' was not approved.",
                employeeEmail, businessName, employeeName, businessName);
    }

    /**
     * Notify the client that their booking is confirmed.
     */
    public void notifyClientBookingConfirmed(String clientEmail, String businessName, String serviceName, Instant startTime) {
        if (clientEmail == null || clientEmail.isBlank()) {
            return;
        }
        log.info("[EMAIL] To: {} | Subject: Booking confirmed at {} | " +
                        "Your '{}' on {} is confirmed.",
                clientEmail, businessName, serviceName, startTime);
    }

    /**
     * Notify the client that their booking was cancelled.
     */
    public void notifyClientBookingCancelled(String clientEmail, String businessName, String serviceName, Instant startTime) {
        if (clientEmail == null || clientEmail.isBlank()) {
            return;
        }
        log.info("[EMAIL] To: {} | Subject: Booking cancelled at {} | " +
                        "Your '{}' on {} was cancelled.",
                clientEmail, businessName, serviceName, startTime);
    }
}

