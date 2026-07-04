package com.alexburada.TimeTag.registration;

import com.alexburada.TimeTag.email.EmailMessage;
import com.alexburada.TimeTag.email.EmailSender;
import com.alexburada.TimeTag.registration.notification.EmailNotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class EmailNotificationServiceTest {

    /** 07:30 UTC is 10:30 in Bucharest during summer time. */
    private static final Instant START = Instant.parse("2026-07-10T07:30:00Z");
    private static final Instant NEW_START = Instant.parse("2026-07-10T09:30:00Z");

    @Mock private EmailSender emailSender;

    private EmailNotificationService service;

    @BeforeEach
    void setUp() {
        service = new EmailNotificationService(emailSender);
    }

    /** The single message handed to the sender in the test that just ran. */
    private EmailMessage sentMessage() {
        ArgumentCaptor<EmailMessage> captor = ArgumentCaptor.forClass(EmailMessage.class);
        verify(emailSender).send(captor.capture());
        return captor.getValue();
    }

    @Test
    void notifyOwnerPendingRegistration_tellsOwnerWhoAppliedWhere() {
        service.notifyOwnerPendingRegistration("owner@example.com", "Acme Salon", "Ana Pop");

        EmailMessage message = sentMessage();
        assertThat(message.to()).isEqualTo("owner@example.com");
        assertThat(message.subject()).contains("pending approval");
        assertThat(message.body()).contains("Ana Pop").contains("Acme Salon");
    }

    @Test
    void notifyEmployeeApproved_welcomesTheEmployee() {
        service.notifyEmployeeApproved("ana@example.com", "Ana Pop", "Acme Salon");

        EmailMessage message = sentMessage();
        assertThat(message.to()).isEqualTo("ana@example.com");
        assertThat(message.subject()).contains("Acme Salon").contains("approved");
        assertThat(message.body()).contains("Ana Pop").contains("Welcome aboard");
    }

    @Test
    void notifyEmployeeApproved_noEmailOnFile_skipsSending() {
        service.notifyEmployeeApproved(null, "Ana Pop", "Acme Salon");

        verifyNoInteractions(emailSender);
    }

    @Test
    void notifyEmployeeRejected_informsTheEmployee() {
        service.notifyEmployeeRejected("ana@example.com", "Ana Pop", "Acme Salon");

        EmailMessage message = sentMessage();
        assertThat(message.to()).isEqualTo("ana@example.com");
        assertThat(message.subject()).contains("was not approved");
        assertThat(message.body()).contains("Ana Pop").contains("Acme Salon");
    }

    @Test
    void notifyClientBookingConfirmed_confirmsServiceAndBusiness() {
        service.notifyClientBookingConfirmed("client@example.com", "Acme Salon", "Haircut", START);

        EmailMessage message = sentMessage();
        assertThat(message.to()).isEqualTo("client@example.com");
        assertThat(message.subject()).isEqualTo("Booking confirmed at Acme Salon");
        assertThat(message.body()).contains("Haircut").contains("confirmed");
    }

    @Test
    void notifyClientBookingConfirmed_blankEmail_skipsSending() {
        service.notifyClientBookingConfirmed("  ", "Acme Salon", "Haircut", START);

        verifyNoInteractions(emailSender);
    }

    @Test
    void notifyClientBookingCancelled_mentionsTheCancelledService() {
        service.notifyClientBookingCancelled("client@example.com", "Acme Salon", "Haircut", START);

        EmailMessage message = sentMessage();
        assertThat(message.to()).isEqualTo("client@example.com");
        assertThat(message.subject()).isEqualTo("Booking cancelled at Acme Salon");
        assertThat(message.body()).contains("Haircut").contains("cancelled");
    }

    @Test
    void notifyEmployeeBooked_notifiesEmployeeWithRomaniaTime() {
        service.notifyEmployeeBooked("ana@example.com", "Ana Pop", "Client One",
                "Haircut", START, "Acme Salon");

        EmailMessage message = sentMessage();
        assertThat(message.to()).isEqualTo("ana@example.com");
        assertThat(message.subject()).contains("New booking").contains("10 Jul 2026, 10:30");
        assertThat(message.body())
                .contains("Hi Ana Pop")
                .contains("Client One booked 'Haircut'")
                .contains("(Romania time)");
    }

    @Test
    void notifyEmployeeBooked_unknownClient_fallsBackToAClient() {
        service.notifyEmployeeBooked("ana@example.com", "Ana Pop", null,
                "Haircut", START, "Acme Salon");

        assertThat(sentMessage().body()).contains("A client booked 'Haircut'");
    }

    @Test
    void notifyEmployeeCancelled_notifiesTheEmployee() {
        service.notifyEmployeeCancelled("ana@example.com", "Ana Pop", "Client One",
                "Haircut", START, "Acme Salon");

        EmailMessage message = sentMessage();
        assertThat(message.subject()).startsWith("Cancelled:");
        assertThat(message.body()).contains("Client One cancelled their 'Haircut'");
    }

    @Test
    void notifyEmployeeCancelled_noEmailOnFile_skipsSending() {
        service.notifyEmployeeCancelled(null, "Ana Pop", "Client One",
                "Haircut", START, "Acme Salon");

        verifyNoInteractions(emailSender);
    }

    @Test
    void notifyClientAppointmentReminder_presentsEmployeeAsSenderAndReplyTo() {
        service.notifyClientAppointmentReminder("client@example.com", "Client One", "Acme Salon",
                "Haircut", START, "Ana Pop", "ana@example.com");

        EmailMessage message = sentMessage();
        assertThat(message.to()).isEqualTo("client@example.com");
        assertThat(message.replyTo()).isEqualTo("ana@example.com");
        assertThat(message.fromName()).isEqualTo("Ana Pop · Acme Salon");
        assertThat(message.body())
                .contains("Bună, Client One,")
                .contains("Haircut")
                .contains("10 iulie 2026, 10:30")
                .contains("Ana Pop, Acme Salon");
    }

    @Test
    void notifyClientAppointmentReminder_withoutEmployee_signsAsTheTeam() {
        service.notifyClientAppointmentReminder("client@example.com", null, "Acme Salon",
                "Haircut", START, null, null);

        EmailMessage message = sentMessage();
        assertThat(message.fromName()).isEqualTo("Acme Salon");
        assertThat(message.body())
                .contains("Bună,")
                .contains("Echipa Acme Salon");
    }

    @Test
    void notifyClientAppointmentReminder_noEmail_skipsSending() {
        service.notifyClientAppointmentReminder(null, "Client One", "Acme Salon",
                "Haircut", START, "Ana Pop", "ana@example.com");

        verifyNoInteractions(emailSender);
    }

    @Test
    void notifyClientBookingRescheduled_showsOldAndNewTime() {
        service.notifyClientBookingRescheduled("client@example.com", "Acme Salon", "Haircut",
                START, NEW_START);

        EmailMessage message = sentMessage();
        assertThat(message.subject()).isEqualTo("Booking rescheduled at Acme Salon");
        assertThat(message.body())
                .contains("moved from 10 Jul 2026, 10:30")
                .contains("to 10 Jul 2026, 12:30");
    }

    @Test
    void notifyClientBookingRescheduled_blankEmail_skipsSending() {
        service.notifyClientBookingRescheduled("", "Acme Salon", "Haircut", START, NEW_START);

        verifyNoInteractions(emailSender);
    }

    @Test
    void notifyEmployeeRescheduled_showsOldAndNewTime() {
        service.notifyEmployeeRescheduled("ana@example.com", "Ana Pop", "Client One",
                "Haircut", START, NEW_START, "Acme Salon");

        EmailMessage message = sentMessage();
        assertThat(message.to()).isEqualTo("ana@example.com");
        assertThat(message.subject()).startsWith("Rescheduled:");
        assertThat(message.body())
                .contains("Client One's 'Haircut'")
                .contains("moved from 10 Jul 2026, 10:30 to 10 Jul 2026, 12:30");
    }

    @Test
    void notifyEmployeeRescheduled_noEmailOnFile_skipsSending() {
        service.notifyEmployeeRescheduled(null, "Ana Pop", "Client One",
                "Haircut", START, NEW_START, "Acme Salon");

        verifyNoInteractions(emailSender);
    }
}
