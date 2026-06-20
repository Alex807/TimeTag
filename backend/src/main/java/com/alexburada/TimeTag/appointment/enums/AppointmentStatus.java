package com.alexburada.TimeTag.appointment.enums;

/**
 * Lifecycle of an appointment. CONFIRMED is the created state; a client can move it to CANCELLED.
 * COMPLETED is defined for the future (past appointments) but unused in the MVP.
 */
public enum AppointmentStatus {
    CONFIRMED,
    CANCELLED,
    COMPLETED
}
