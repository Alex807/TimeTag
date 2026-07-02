package com.alexburada.TimeTag.appointment.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Configuration for the appointment background jobs, bound from {@code timetag.appointment-jobs}.
 * Mirrors {@link com.alexburada.TimeTag.email.EmailProperties}: a small typed holder so the values
 * are easy to find and override per environment. The cron expressions are read straight by the
 * {@code @Scheduled} triggers via property placeholders; only the runtime value below is read in code.
 */
@Component
@ConfigurationProperties(prefix = "timetag.appointment-jobs")
@Getter
@Setter
public class AppointmentJobProperties {

    /** Minimum minutes before an employee may manually re-send a reminder for the same appointment. */
    private int reminderCooldownMinutes = 60;
}
