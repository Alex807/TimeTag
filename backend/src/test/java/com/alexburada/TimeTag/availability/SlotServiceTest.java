package com.alexburada.TimeTag.availability;

import com.alexburada.TimeTag.appointment.entity.Appointment;
import com.alexburada.TimeTag.appointment.enums.AppointmentStatus;
import com.alexburada.TimeTag.appointment.repository.AppointmentRepository;
import com.alexburada.TimeTag.breaks.entity.BreakBlock;
import com.alexburada.TimeTag.breaks.repository.BreakBlockRepository;
import com.alexburada.TimeTag.availability.dto.AvailableSlotsResponse;
import com.alexburada.TimeTag.availability.entity.WorkingHours;
import com.alexburada.TimeTag.availability.repository.WorkingHoursRepository;
import com.alexburada.TimeTag.availability.service.SlotServiceImpl;
import com.alexburada.TimeTag.exception.EmployeeNotQualifiedException;
import com.alexburada.TimeTag.exception.ServiceNotFoundException;
import com.alexburada.TimeTag.offering.entity.EmployeeService;
import com.alexburada.TimeTag.offering.entity.Service;
import com.alexburada.TimeTag.offering.enums.ServiceCategory;
import com.alexburada.TimeTag.offering.repository.EmployeeServiceRepository;
import com.alexburada.TimeTag.offering.repository.ServiceRepository;
import com.alexburada.TimeTag.registration.entity.Employee;
import com.alexburada.TimeTag.registration.repository.EmployeeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SlotServiceTest {

    private static final ZoneId BUCHAREST = ZoneId.of("Europe/Bucharest");
    private static final LocalDate DATE = LocalDate.of(2026, 6, 22); // fixed test date

    @Mock private ServiceRepository serviceRepository;
    @Mock private EmployeeServiceRepository employeeServiceRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private WorkingHoursRepository workingHoursRepository;
    @Mock private AppointmentRepository appointmentRepository;
    @Mock private BreakBlockRepository breakBlockRepository;

    private SlotServiceImpl slotService;

    private UUID serviceId;
    private UUID employeeId;
    private Service service;
    private Employee employee;

    @BeforeEach
    void setUp() {
        serviceId = UUID.randomUUID();
        employeeId = UUID.randomUUID();

        service = Service.builder()
                .id(serviceId)
                .name("Haircut")
                .price(new BigDecimal("50.00"))
                .durationMinutes(30)
                .category(ServiceCategory.HAIR)
                .active(true)
                .build();

        employee = Employee.builder()
                .id(employeeId)
                .name("Ana Pop")
                .build();

        // Default "now" = midnight on the test date, so nothing counts as in the past.
        slotService = newServiceWithNow(at(0, 0));
    }

    private SlotServiceImpl newServiceWithNow(Instant now) {
        Clock fixed = Clock.fixed(now, ZoneOffset.UTC);
        return new SlotServiceImpl(serviceRepository, employeeServiceRepository,
                employeeRepository, workingHoursRepository, appointmentRepository, breakBlockRepository, fixed);
    }

    private static Instant at(int hour, int minute) {
        return DATE.atTime(hour, minute).atZone(BUCHAREST).toInstant();
    }

    private WorkingHours nineToFive() {
        return WorkingHours.builder()
                .id(UUID.randomUUID()).employee(employee).dayOfWeek(DATE.getDayOfWeek())
                .startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(17, 0)).build();
    }

    private void stubQualifiedSingleEmployee() {
        when(serviceRepository.findByIdAndActiveTrue(serviceId)).thenReturn(Optional.of(service));
        when(employeeServiceRepository.existsByEmployee_IdAndService_Id(employeeId, serviceId)).thenReturn(true);
        when(employeeRepository.findByIdAndActiveTrue(employeeId)).thenReturn(Optional.of(employee));
    }

    private void stubNoAppointments() {
        when(appointmentRepository.findByEmployee_IdAndStatusAndStartTimeGreaterThanEqualAndStartTimeLessThan(
                eq(employeeId), eq(AppointmentStatus.CONFIRMED), any(), any())).thenReturn(List.of());
    }

    @Test
    void fullDay_noAppointments_returnsAllSlots() {
        stubQualifiedSingleEmployee();
        when(workingHoursRepository.findByEmployee_IdAndDayOfWeek(employeeId, DATE.getDayOfWeek()))
                .thenReturn(Optional.of(nineToFive()));
        stubNoAppointments();

        AvailableSlotsResponse response = slotService.getAvailableSlots(serviceId, employeeId, DATE, null, 15);

        assertThat(response.durationMinutes()).isEqualTo(30);
        assertThat(response.employees()).hasSize(1);
        List<Instant> slots = response.employees().get(0).slots();
        // 09:00 .. 16:30 inclusive, every 15 min => 31 slots
        assertThat(slots).hasSize(31);
        assertThat(slots.get(0)).isEqualTo(at(9, 0));
        assertThat(slots.get(slots.size() - 1)).isEqualTo(at(16, 30));
    }

    @Test
    void existingAppointment_removesOverlappingSlots() {
        stubQualifiedSingleEmployee();
        when(workingHoursRepository.findByEmployee_IdAndDayOfWeek(employeeId, DATE.getDayOfWeek()))
                .thenReturn(Optional.of(nineToFive()));
        Appointment booked = Appointment.builder()
                .id(UUID.randomUUID()).employee(employee)
                .status(AppointmentStatus.CONFIRMED)
                .startTime(at(10, 0)).endTime(at(10, 30)).build();
        when(appointmentRepository.findByEmployee_IdAndStatusAndStartTimeGreaterThanEqualAndStartTimeLessThan(
                eq(employeeId), eq(AppointmentStatus.CONFIRMED), any(), any())).thenReturn(List.of(booked));

        List<Instant> slots = slotService.getAvailableSlots(serviceId, employeeId, DATE, null, 15)
                .employees().get(0).slots();

        // A 30-min service overlapping [10:00,10:30): starts 09:45, 10:00, 10:15 are blocked.
        assertThat(slots).doesNotContain(at(9, 45), at(10, 0), at(10, 15));
        // Back-to-back is allowed: 09:30 (ends 10:00) and 10:30 (starts at the appt's end) remain.
        assertThat(slots).contains(at(9, 30), at(10, 30));
    }

    @Test
    void hidesSlotsOverlappingTheClientsOwnAppointments() {
        stubQualifiedSingleEmployee();
        when(workingHoursRepository.findByEmployee_IdAndDayOfWeek(employeeId, DATE.getDayOfWeek()))
                .thenReturn(Optional.of(nineToFive()));
        stubNoAppointments();
        // The caller (Maria) already has a CONFIRMED 10:00–10:45 appointment at ANOTHER business.
        Appointment ownElsewhere = Appointment.builder()
                .id(UUID.randomUUID())
                .status(AppointmentStatus.CONFIRMED)
                .startTime(at(10, 0)).endTime(at(10, 45)).build();
        when(appointmentRepository.findByClientEmailIgnoreCaseAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
                eq("maria@example.com"), eq(AppointmentStatus.CONFIRMED), any(), any()))
                .thenReturn(List.of(ownElsewhere));

        List<Instant> slots = slotService.getAvailableSlots(serviceId, employeeId, DATE, "maria@example.com", 15)
                .employees().get(0).slots();

        // A 30-min haircut vs Maria's [10:00,10:45): 09:45, 10:00, 10:15, 10:30 starts all clash.
        assertThat(slots).doesNotContain(at(9, 45), at(10, 0), at(10, 15), at(10, 30));
        // Back-to-back is allowed: 09:30 (ends 10:00) and 10:45 (starts at her appt's end) remain.
        assertThat(slots).contains(at(9, 30), at(10, 45));
    }

    @Test
    void coarserGranularity_offersFewerAlignedStartTimes() {
        stubQualifiedSingleEmployee();
        when(workingHoursRepository.findByEmployee_IdAndDayOfWeek(employeeId, DATE.getDayOfWeek()))
                .thenReturn(Optional.of(nineToFive()));
        stubNoAppointments();

        List<Instant> slots = slotService.getAvailableSlots(serviceId, employeeId, DATE, null, 30)
                .employees().get(0).slots();

        // 30-min grid from 09:00: starts land on :00 and :30 only.
        assertThat(slots).contains(at(9, 0), at(9, 30), at(10, 0));
        assertThat(slots).doesNotContain(at(9, 15), at(9, 45));
        // 30-min service, 09:00–17:00 window, stepping 30 min: 09:00 .. 16:30 => 16 starts.
        assertThat(slots).hasSize(16);
    }

    @Test
    void breakBlocksOverlappingSlots() {
        stubQualifiedSingleEmployee();
        when(workingHoursRepository.findByEmployee_IdAndDayOfWeek(employeeId, DATE.getDayOfWeek()))
                .thenReturn(Optional.of(nineToFive()));
        stubNoAppointments();
        BreakBlock lunch = BreakBlock.builder()
                .id(UUID.randomUUID()).employee(employee)
                .startTime(at(12, 0)).endTime(at(13, 0)).build();
        when(breakBlockRepository.findByEmployee_IdAndStartTimeLessThanAndEndTimeGreaterThanOrderByStartTime(
                eq(employeeId), any(), any())).thenReturn(List.of(lunch));

        List<Instant> slots = slotService.getAvailableSlots(serviceId, employeeId, DATE, null, 15)
                .employees().get(0).slots();

        // A 30-min service overlapping the [12:00,13:00) break: 11:45..12:45 starts are blocked.
        assertThat(slots).doesNotContain(at(11, 45), at(12, 0), at(12, 30), at(12, 45));
        // Back-to-back is allowed: 11:30 (ends 12:00) and 13:00 (starts at the break's end) remain.
        assertThat(slots).contains(at(11, 30), at(13, 0));
    }

    @Test
    void noScheduleThatDay_returnsEmpty() {
        stubQualifiedSingleEmployee();
        when(workingHoursRepository.findByEmployee_IdAndDayOfWeek(employeeId, DATE.getDayOfWeek()))
                .thenReturn(Optional.empty());

        List<Instant> slots = slotService.getAvailableSlots(serviceId, employeeId, DATE, null, 15)
                .employees().get(0).slots();

        assertThat(slots).isEmpty();
    }

    @Test
    void pastSlots_areFiltered() {
        slotService = newServiceWithNow(at(11, 0)); // now = 11:00 on the test date
        stubQualifiedSingleEmployee();
        when(workingHoursRepository.findByEmployee_IdAndDayOfWeek(employeeId, DATE.getDayOfWeek()))
                .thenReturn(Optional.of(nineToFive()));
        stubNoAppointments();

        List<Instant> slots = slotService.getAvailableSlots(serviceId, employeeId, DATE, null, 15)
                .employees().get(0).slots();

        assertThat(slots).doesNotContain(at(10, 45));
        assertThat(slots.get(0)).isEqualTo(at(11, 0));
    }

    @Test
    void specificEmployee_notQualified_throws() {
        when(serviceRepository.findByIdAndActiveTrue(serviceId)).thenReturn(Optional.of(service));
        when(employeeServiceRepository.existsByEmployee_IdAndService_Id(employeeId, serviceId)).thenReturn(false);

        assertThatThrownBy(() -> slotService.getAvailableSlots(serviceId, employeeId, DATE, null, 15))
                .isInstanceOf(EmployeeNotQualifiedException.class);
    }

    @Test
    void serviceNotFound_throws() {
        when(serviceRepository.findByIdAndActiveTrue(serviceId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> slotService.getAvailableSlots(serviceId, employeeId, DATE, null, 15))
                .isInstanceOf(ServiceNotFoundException.class);
    }

    @Test
    void anyEmployee_returnsSlotsPerQualifiedEmployee() {
        Employee other = Employee.builder().id(UUID.randomUUID()).name("Mihai F.").build();
        EmployeeService link1 = EmployeeService.builder().id(UUID.randomUUID()).employee(employee).service(service).build();
        EmployeeService link2 = EmployeeService.builder().id(UUID.randomUUID()).employee(other).service(service).build();

        when(serviceRepository.findByIdAndActiveTrue(serviceId)).thenReturn(Optional.of(service));
        when(employeeServiceRepository.findWithEmployeeByServiceId(serviceId)).thenReturn(List.of(link1, link2));
        when(workingHoursRepository.findByEmployee_IdAndDayOfWeek(any(), eq(DATE.getDayOfWeek())))
                .thenReturn(Optional.of(nineToFive()));
        when(appointmentRepository.findByEmployee_IdAndStatusAndStartTimeGreaterThanEqualAndStartTimeLessThan(
                any(), eq(AppointmentStatus.CONFIRMED), any(), any())).thenReturn(List.of());

        AvailableSlotsResponse response = slotService.getAvailableSlots(serviceId, null, DATE, null, 15);

        assertThat(response.employees()).hasSize(2);
        assertThat(response.employees()).allSatisfy(es -> assertThat(es.slots()).isNotEmpty());
    }

    @Test
    void excludeAppointmentId_offersTheMovedAppointmentsOwnTimes() {
        stubQualifiedSingleEmployee();
        when(workingHoursRepository.findByEmployee_IdAndDayOfWeek(employeeId, DATE.getDayOfWeek()))
                .thenReturn(Optional.of(nineToFive()));
        UUID movedId = UUID.randomUUID();
        // The appointment being rescheduled: it belongs to the employee AND is the caller's own booking,
        // so it would normally block its own [10:00,10:30) slot via both filters.
        Appointment moved = Appointment.builder()
                .id(movedId).employee(employee)
                .status(AppointmentStatus.CONFIRMED)
                .startTime(at(10, 0)).endTime(at(10, 30)).build();
        when(appointmentRepository.findByEmployee_IdAndStatusAndStartTimeGreaterThanEqualAndStartTimeLessThan(
                eq(employeeId), eq(AppointmentStatus.CONFIRMED), any(), any())).thenReturn(List.of(moved));
        when(appointmentRepository.findByClientEmailIgnoreCaseAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
                eq("maria@example.com"), eq(AppointmentStatus.CONFIRMED), any(), any())).thenReturn(List.of(moved));

        List<Instant> slots = slotService
                .getAvailableSlots(serviceId, employeeId, DATE, "maria@example.com", 15, movedId)
                .employees().get(0).slots();

        // Excluded from BOTH the employee and client-own sets, its own slot and nearby starts return.
        assertThat(slots).contains(at(9, 45), at(10, 0), at(10, 15), at(10, 30));
    }
}
