package com.alexburada.TimeTag.appointment.service;

import com.alexburada.TimeTag.appointment.entity.Appointment;
import com.alexburada.TimeTag.appointment.enums.AppointmentStatus;
import com.alexburada.TimeTag.appointment.repository.AppointmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.Clock;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class AppointmentLifecycleServiceImpl implements AppointmentLifecycleService {

    private final AppointmentRepository appointmentRepository;
    private final Clock clock;

    @Override
    @Transactional
    public int completePastAppointments() {
        Instant now = Instant.now(clock);
        List<Appointment> due = appointmentRepository.findByStatusAndEndTimeLessThan(AppointmentStatus.CONFIRMED, now);
        due.forEach(appointment -> appointment.setStatus(AppointmentStatus.COMPLETED));
        appointmentRepository.saveAll(due);
        if (!due.isEmpty()) {
            log.info("Marked {} past appointment(s) as COMPLETED.", due.size());
        }
        return due.size();
    }
}
