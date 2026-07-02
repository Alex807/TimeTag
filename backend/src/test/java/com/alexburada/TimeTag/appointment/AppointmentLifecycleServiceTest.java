package com.alexburada.TimeTag.appointment;

import com.alexburada.TimeTag.appointment.entity.Appointment;
import com.alexburada.TimeTag.appointment.enums.AppointmentStatus;
import com.alexburada.TimeTag.appointment.repository.AppointmentRepository;
import com.alexburada.TimeTag.appointment.service.AppointmentLifecycleServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppointmentLifecycleServiceTest {

    private static final Instant NOW = Instant.parse("2026-06-20T08:00:00Z");

    @Mock private AppointmentRepository appointmentRepository;

    /** Fixed clock so "now" (and therefore which appointments have elapsed) is deterministic. */
    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

    private AppointmentLifecycleServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AppointmentLifecycleServiceImpl(appointmentRepository, clock);
    }

    @Test
    void completePastAppointments_flipsConfirmedThatHaveEnded() {
        Appointment ended = Appointment.builder()
                .id(UUID.randomUUID())
                .status(AppointmentStatus.CONFIRMED)
                .startTime(NOW.minusSeconds(7200))
                .endTime(NOW.minusSeconds(3600))
                .build();
        when(appointmentRepository.findByStatusAndEndTimeLessThan(AppointmentStatus.CONFIRMED, NOW))
                .thenReturn(List.of(ended));

        int updated = service.completePastAppointments();

        assertThat(updated).isEqualTo(1);
        assertThat(ended.getStatus()).isEqualTo(AppointmentStatus.COMPLETED);
        verify(appointmentRepository).saveAll(List.of(ended));
    }

    @Test
    void completePastAppointments_noneDue_returnsZero() {
        when(appointmentRepository.findByStatusAndEndTimeLessThan(AppointmentStatus.CONFIRMED, NOW))
                .thenReturn(List.of());

        int updated = service.completePastAppointments();

        assertThat(updated).isZero();
        verify(appointmentRepository).saveAll(List.of());
    }
}
