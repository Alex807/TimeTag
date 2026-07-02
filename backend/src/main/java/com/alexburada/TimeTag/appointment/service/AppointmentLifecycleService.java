package com.alexburada.TimeTag.appointment.service;

/**
 * Advances appointments through their lifecycle on a schedule. For now this only closes out past
 * appointments; the manual client actions (book/cancel) live in {@link AppointmentService}.
 */
public interface AppointmentLifecycleService {

    /**
     * Marks every CONFIRMED appointment whose end time has already passed as COMPLETED.
     *
     * @return how many appointments were updated
     */
    int completePastAppointments();
}
