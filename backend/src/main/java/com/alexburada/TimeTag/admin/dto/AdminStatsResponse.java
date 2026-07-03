package com.alexburada.TimeTag.admin.dto;

/** Aggregate platform counts shown on the admin dashboard. */
public record AdminStatsResponse(
        long businessesTotal,
        long businessesActive,
        long usersTotal,
        long owners,
        long employees,
        long clients,
        long appointmentsTotal,
        long appointmentsConfirmed,
        long appointmentsCompleted,
        long appointmentsCancelled,
        long servicesTotal,
        long reviewsTotal
) {}
