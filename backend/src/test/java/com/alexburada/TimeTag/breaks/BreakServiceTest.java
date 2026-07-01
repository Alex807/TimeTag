package com.alexburada.TimeTag.breaks;

import com.alexburada.TimeTag.appointment.enums.AppointmentStatus;
import com.alexburada.TimeTag.appointment.repository.AppointmentRepository;
import com.alexburada.TimeTag.breaks.dto.BreakResponse;
import com.alexburada.TimeTag.breaks.dto.CreateBreakRequest;
import com.alexburada.TimeTag.breaks.entity.BreakBlock;
import com.alexburada.TimeTag.breaks.mapper.BreakMapper;
import com.alexburada.TimeTag.breaks.repository.BreakBlockRepository;
import com.alexburada.TimeTag.breaks.service.BreakServiceImpl;
import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.business.repository.BusinessRepository;
import com.alexburada.TimeTag.exception.BreakConflictException;
import com.alexburada.TimeTag.exception.BreakNotFoundException;
import com.alexburada.TimeTag.exception.BusinessOwnershipException;
import com.alexburada.TimeTag.exception.EmployeeNotFoundException;
import com.alexburada.TimeTag.exception.InvalidBreakException;
import com.alexburada.TimeTag.registration.entity.Employee;
import com.alexburada.TimeTag.registration.repository.EmployeeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BreakServiceTest {

    @Mock private BreakBlockRepository breakBlockRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private BusinessRepository businessRepository;
    @Mock private AppointmentRepository appointmentRepository;

    // Real mapper so the response mapping is exercised end to end.
    private final BreakMapper breakMapper = new BreakMapper();

    private BreakServiceImpl service;

    private UUID employeeId;
    private Employee employee;
    private Instant now;

    @BeforeEach
    void setUp() {
        employeeId = UUID.randomUUID();
        employee = Employee.builder().id(employeeId).name("Ana Pop").build();
        // Fixed "now" so the past-break guard is deterministic.
        now = Instant.parse("2026-06-22T08:00:00Z");
        Clock clock = Clock.fixed(now, ZoneOffset.UTC);
        service = new BreakServiceImpl(
                breakBlockRepository, employeeRepository, businessRepository, appointmentRepository, breakMapper, clock);
    }

    private CreateBreakRequest request(Instant start, Instant end) {
        return new CreateBreakRequest(start, end, "Lunch");
    }

    @Test
    void createBreak_succeeds() {
        Instant start = now.plusSeconds(3600);
        Instant end = now.plusSeconds(7200);
        when(employeeRepository.findByIdAndActiveTrue(employeeId)).thenReturn(Optional.of(employee));
        when(appointmentRepository.countByEmployee_IdAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
                eq(employeeId), eq(AppointmentStatus.CONFIRMED), eq(end), eq(start))).thenReturn(0L);
        when(breakBlockRepository.save(any(BreakBlock.class))).thenAnswer(inv -> {
            BreakBlock b = inv.getArgument(0);
            b.setId(UUID.randomUUID());
            return b;
        });

        BreakResponse response = service.createBreak(employeeId, request(start, end));

        assertThat(response.startTime()).isEqualTo(start);
        assertThat(response.endTime()).isEqualTo(end);
        assertThat(response.employeeId()).isEqualTo(employeeId);
        verify(breakBlockRepository).save(any(BreakBlock.class));
    }

    @Test
    void createBreak_startNotBeforeEnd_throws() {
        Instant t = now.plusSeconds(3600);
        when(employeeRepository.findByIdAndActiveTrue(employeeId)).thenReturn(Optional.of(employee));

        assertThatThrownBy(() -> service.createBreak(employeeId, request(t, t)))
                .isInstanceOf(InvalidBreakException.class);
        verify(breakBlockRepository, never()).save(any());
    }

    @Test
    void createBreak_entirelyInThePast_throws() {
        Instant start = now.minusSeconds(7200);
        Instant end = now.minusSeconds(3600);
        when(employeeRepository.findByIdAndActiveTrue(employeeId)).thenReturn(Optional.of(employee));

        assertThatThrownBy(() -> service.createBreak(employeeId, request(start, end)))
                .isInstanceOf(InvalidBreakException.class);
        verify(breakBlockRepository, never()).save(any());
    }

    @Test
    void createBreak_overlapsConfirmedAppointment_throwsConflict() {
        Instant start = now.plusSeconds(3600);
        Instant end = now.plusSeconds(7200);
        when(employeeRepository.findByIdAndActiveTrue(employeeId)).thenReturn(Optional.of(employee));
        when(appointmentRepository.countByEmployee_IdAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
                eq(employeeId), eq(AppointmentStatus.CONFIRMED), eq(end), eq(start))).thenReturn(1L);

        assertThatThrownBy(() -> service.createBreak(employeeId, request(start, end)))
                .isInstanceOf(BreakConflictException.class);
        verify(breakBlockRepository, never()).save(any());
    }

    @Test
    void createBreak_employeeNotFound_throws() {
        when(employeeRepository.findByIdAndActiveTrue(employeeId)).thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                service.createBreak(employeeId, request(now.plusSeconds(3600), now.plusSeconds(7200))))
                .isInstanceOf(EmployeeNotFoundException.class);
    }

    @Test
    void deleteBreak_succeeds() {
        UUID breakId = UUID.randomUUID();
        BreakBlock block = BreakBlock.builder().id(breakId).employee(employee)
                .startTime(now.plusSeconds(3600)).endTime(now.plusSeconds(7200)).build();
        when(breakBlockRepository.findById(breakId)).thenReturn(Optional.of(block));

        service.deleteBreak(breakId, employeeId);

        verify(breakBlockRepository).delete(block);
    }

    @Test
    void deleteBreak_notOwnEmployee_throwsNotFound() {
        UUID breakId = UUID.randomUUID();
        Employee other = Employee.builder().id(UUID.randomUUID()).name("Other").build();
        BreakBlock block = BreakBlock.builder().id(breakId).employee(other)
                .startTime(now.plusSeconds(3600)).endTime(now.plusSeconds(7200)).build();
        when(breakBlockRepository.findById(breakId)).thenReturn(Optional.of(block));

        assertThatThrownBy(() -> service.deleteBreak(breakId, employeeId))
                .isInstanceOf(BreakNotFoundException.class);
        verify(breakBlockRepository, never()).delete(any());
    }

    @Test
    void getEmployeeBreaksForOwner_owner_returnsBreaks() {
        UUID businessId = UUID.randomUUID();
        Employee emp = Employee.builder().id(employeeId).businessId(businessId).name("Ana").build();
        Business business = Business.builder().id(businessId).ownerEmail("owner@acme.com").build();
        BreakBlock block = BreakBlock.builder().id(UUID.randomUUID()).employee(emp)
                .startTime(now.plusSeconds(3600)).endTime(now.plusSeconds(7200)).reason("Lunch").build();
        when(employeeRepository.findById(employeeId)).thenReturn(Optional.of(emp));
        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));
        when(breakBlockRepository.findByEmployee_IdAndStartTimeLessThanAndEndTimeGreaterThanOrderByStartTime(
                eq(employeeId), any(), any())).thenReturn(List.of(block));

        List<BreakResponse> result =
                service.getEmployeeBreaksForOwner(employeeId, "owner@acme.com", LocalDate.parse("2026-06-22"));

        assertThat(result).hasSize(1);
        assertThat(result.get(0).reason()).isEqualTo("Lunch");
    }

    @Test
    void getEmployeeBreaksForOwner_notOwner_throws() {
        UUID businessId = UUID.randomUUID();
        Employee emp = Employee.builder().id(employeeId).businessId(businessId).name("Ana").build();
        Business business = Business.builder().id(businessId).ownerEmail("owner@acme.com").build();
        when(employeeRepository.findById(employeeId)).thenReturn(Optional.of(emp));
        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));

        assertThatThrownBy(() -> service.getEmployeeBreaksForOwner(
                employeeId, "hacker@evil.com", LocalDate.parse("2026-06-22")))
                .isInstanceOf(BusinessOwnershipException.class);
        verify(breakBlockRepository, never())
                .findByEmployee_IdAndStartTimeLessThanAndEndTimeGreaterThanOrderByStartTime(any(), any(), any());
    }
}
