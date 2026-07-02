package com.alexburada.TimeTag.appointment;

import com.alexburada.TimeTag.appointment.config.AppointmentJobProperties;
import com.alexburada.TimeTag.appointment.dto.ReminderResponse;
import com.alexburada.TimeTag.appointment.entity.Appointment;
import com.alexburada.TimeTag.appointment.enums.AppointmentStatus;
import com.alexburada.TimeTag.appointment.repository.AppointmentRepository;
import com.alexburada.TimeTag.appointment.service.AppointmentReminderServiceImpl;
import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.business.enums.BusinessCategory;
import com.alexburada.TimeTag.exception.AppointmentAccessException;
import com.alexburada.TimeTag.exception.AppointmentNotFoundException;
import com.alexburada.TimeTag.exception.AppointmentNotRemindableException;
import com.alexburada.TimeTag.exception.EmailDeliveryException;
import com.alexburada.TimeTag.exception.ReminderCooldownException;
import com.alexburada.TimeTag.offering.entity.Service;
import com.alexburada.TimeTag.offering.enums.ServiceCategory;
import com.alexburada.TimeTag.registration.entity.Employee;
import com.alexburada.TimeTag.registration.notification.EmailNotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppointmentReminderServiceTest {

    private static final ZoneId BUCHAREST = ZoneId.of("Europe/Bucharest");
    private static final Instant NOW = Instant.parse("2026-06-20T08:00:00Z");

    @Mock private AppointmentRepository appointmentRepository;
    @Mock private EmailNotificationService emailNotificationService;

    /** Fixed clock so the "still upcoming" check is deterministic. */
    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

    private AppointmentReminderServiceImpl service;

    private UUID employeeId;
    private UUID appointmentId;
    private Employee employee;
    private Business business;
    private Appointment appointment;
    private Instant futureStart;

    @BeforeEach
    void setUp() {
        AppointmentJobProperties jobProperties = new AppointmentJobProperties(); // default 24h lead
        service = new AppointmentReminderServiceImpl(
                appointmentRepository, emailNotificationService, jobProperties, clock);

        employeeId = UUID.randomUUID();
        appointmentId = UUID.randomUUID();

        business = Business.builder()
                .id(UUID.randomUUID())
                .ownerEmail("owner@example.com")
                .businessName("Acme Salon")
                .primaryEmail("contact@acme.com")
                .primaryPhoneNumber("0700000000")
                .businessCategory(BusinessCategory.BEAUTY)
                .build();

        Service offering = Service.builder()
                .id(UUID.randomUUID())
                .name("Haircut")
                .price(new BigDecimal("50.00"))
                .durationMinutes(30)
                .category(ServiceCategory.HAIR)
                .active(true)
                .build();
        offering.setBusiness(business);

        employee = Employee.builder()
                .id(employeeId).businessId(business.getId()).name("Ana Pop").email("ana@example.com").build();

        futureStart = LocalDate.of(2026, 6, 22).atTime(10, 0).atZone(BUCHAREST).toInstant();

        appointment = Appointment.builder()
                .id(appointmentId)
                .business(business)
                .service(offering)
                .employee(employee)
                .clientEmail("client@example.com")
                .clientName("Client One")
                .startTime(futureStart)
                .endTime(futureStart.plusSeconds(1800))
                .status(AppointmentStatus.CONFIRMED)
                .build();
    }

    @Test
    void sendReminder_confirmedUpcoming_sendsEmailAndStamps() {
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));

        ReminderResponse response = service.sendReminder(employeeId, appointmentId);

        // Employee is the sender identity: name for the display, email for Reply-To.
        verify(emailNotificationService).notifyClientAppointmentReminder(
                "client@example.com", "Client One", "Acme Salon", "Haircut",
                futureStart, "Ana Pop", "ana@example.com");
        verify(appointmentRepository).save(appointment);
        assertThat(appointment.getReminderSentAt()).isEqualTo(NOW);
        assertThat(response.sentAt()).isEqualTo(NOW);
    }

    @Test
    void sendReminder_employeeHasNoEmail_repliesToBusinessInbox() {
        employee.setEmail(null);
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));

        service.sendReminder(employeeId, appointmentId);

        verify(emailNotificationService).notifyClientAppointmentReminder(
                "client@example.com", "Client One", "Acme Salon", "Haircut",
                futureStart, "Ana Pop", "contact@acme.com");
    }

    @Test
    void sendReminder_pastAppointment_throwsAndDoesNothing() {
        appointment.setStartTime(NOW.minusSeconds(3600));
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));

        assertThatThrownBy(() -> service.sendReminder(employeeId, appointmentId))
                .isInstanceOf(AppointmentNotRemindableException.class);
        verifyNoInteractions(emailNotificationService);
        verify(appointmentRepository, never()).save(any());
        assertThat(appointment.getReminderSentAt()).isNull();
    }

    @Test
    void sendReminder_withinCooldown_throwsAndDoesNotResend() {
        appointment.setReminderSentAt(NOW.minusSeconds(1800)); // 30 min ago, inside the 60-min cooldown
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));

        assertThatThrownBy(() -> service.sendReminder(employeeId, appointmentId))
                .isInstanceOf(ReminderCooldownException.class);
        verifyNoInteractions(emailNotificationService);
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void sendReminder_afterCooldown_sendsAgain() {
        appointment.setReminderSentAt(NOW.minusSeconds(7200)); // 2h ago, past the 60-min cooldown
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));

        service.sendReminder(employeeId, appointmentId);

        verify(emailNotificationService).notifyClientAppointmentReminder(
                any(), any(), any(), any(), any(), any(), any());
        verify(appointmentRepository).save(appointment);
        assertThat(appointment.getReminderSentAt()).isEqualTo(NOW);
    }

    @Test
    void sendReminder_cancelled_throws() {
        appointment.setStatus(AppointmentStatus.CANCELLED);
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));

        assertThatThrownBy(() -> service.sendReminder(employeeId, appointmentId))
                .isInstanceOf(AppointmentNotRemindableException.class);
        verifyNoInteractions(emailNotificationService);
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void sendReminder_completed_throws() {
        appointment.setStatus(AppointmentStatus.COMPLETED);
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));

        assertThatThrownBy(() -> service.sendReminder(employeeId, appointmentId))
                .isInstanceOf(AppointmentNotRemindableException.class);
        verifyNoInteractions(emailNotificationService);
    }

    @Test
    void sendReminder_appointmentOfAnotherEmployee_throwsAccess() {
        UUID otherEmployeeId = UUID.randomUUID();
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));

        assertThatThrownBy(() -> service.sendReminder(otherEmployeeId, appointmentId))
                .isInstanceOf(AppointmentAccessException.class);
        verifyNoInteractions(emailNotificationService);
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void sendReminder_appointmentNotFound_throws() {
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.sendReminder(employeeId, appointmentId))
                .isInstanceOf(AppointmentNotFoundException.class);
        verifyNoInteractions(emailNotificationService);
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void sendReminder_emailDeliveryFails_doesNotStamp() {
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));
        doThrow(new EmailDeliveryException("smtp down"))
                .when(emailNotificationService).notifyClientAppointmentReminder(
                        any(), any(), any(), any(), any(), any(), any());

        assertThatThrownBy(() -> service.sendReminder(employeeId, appointmentId))
                .isInstanceOf(EmailDeliveryException.class);
        verify(appointmentRepository, never()).save(any());
        assertThat(appointment.getReminderSentAt()).isNull();
    }
}
