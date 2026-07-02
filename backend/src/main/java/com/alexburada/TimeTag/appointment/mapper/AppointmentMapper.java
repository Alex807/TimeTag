package com.alexburada.TimeTag.appointment.mapper;

import com.alexburada.TimeTag.appointment.dto.AppointmentResponse;
import com.alexburada.TimeTag.appointment.dto.OwnerAppointmentResponse;
import com.alexburada.TimeTag.appointment.entity.Appointment;
import com.alexburada.TimeTag.appointment.enums.AppointmentStatus;
import com.alexburada.TimeTag.offering.entity.Service;
import com.alexburada.TimeTag.registration.entity.Employee;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class AppointmentMapper {

    public Appointment toEntity(Service service, Employee employee, String clientEmail, String clientName,
                                Instant startTime, Instant endTime, String notes) {
        return Appointment.builder()
                .business(service.getBusiness())
                .service(service)
                .employee(employee)
                .clientEmail(clientEmail)
                .clientName(clientName)
                .startTime(startTime)
                .endTime(endTime)
                .status(AppointmentStatus.CONFIRMED)
                .notes(notes)
                .build();
    }

    /**
     * Reads the lazy business/service/employee associations, so it must be called inside the
     * transaction that loaded the appointment.
     */
    public AppointmentResponse toResponse(Appointment appointment) {
        return new AppointmentResponse(
                appointment.getId(),
                appointment.getBusiness().getId(),
                appointment.getBusiness().getBusinessName(),
                appointment.getService().getId(),
                appointment.getService().getName(),
                appointment.getService().getPrice(),
                appointment.getEmployee().getId(),
                appointment.getEmployee().getName(),
                appointment.getStartTime(),
                appointment.getEndTime(),
                appointment.getStatus(),
                appointment.getNotes(),
                appointment.getCreatedAt(),
                !appointment.getEmployee().isActive()
        );
    }

    /**
     * Owner/calendar view of an appointment. Reads the lazy service/employee, so it must run
     * inside the loading transaction.
     */
    public OwnerAppointmentResponse toOwnerResponse(Appointment appointment) {
        return new OwnerAppointmentResponse(
                appointment.getId(),
                appointment.getEmployee().getId(),
                appointment.getService().getId(),
                appointment.getClientName(),
                appointment.getClientEmail(),
                appointment.getService().getName(),
                appointment.getStartTime(),
                appointment.getEndTime(),
                appointment.getStatus(),
                appointment.getNotes(),
                appointment.getReminderSentAt()
        );
    }
}
