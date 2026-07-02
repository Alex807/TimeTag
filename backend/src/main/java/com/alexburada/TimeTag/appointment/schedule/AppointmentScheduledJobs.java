package com.alexburada.TimeTag.appointment.schedule;

import com.alexburada.TimeTag.appointment.service.AppointmentLifecycleService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Background triggers for the appointment jobs. Kept as a thin adapter: the real work lives in the
 * services (so it stays unit-testable), and this class only wires them to a schedule. Excluded from
 * the {@code test} profile so jobs never fire during tests. Cron expressions are overridable via
 * {@code timetag.appointment-jobs.*}.
 */
@Component
@Profile("!test")
@RequiredArgsConstructor
public class AppointmentScheduledJobs {

    private final AppointmentLifecycleService lifecycleService;

    /** Hourly: close out appointments whose time has passed. */
    @Scheduled(cron = "${timetag.appointment-jobs.completion-cron:0 0 * * * *}")
    public void completePastAppointments() {
        lifecycleService.completePastAppointments();
    }
}
