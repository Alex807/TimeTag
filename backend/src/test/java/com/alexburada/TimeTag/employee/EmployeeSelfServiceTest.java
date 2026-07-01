package com.alexburada.TimeTag.employee;

import com.alexburada.TimeTag.appointment.mapper.AppointmentMapper;
import com.alexburada.TimeTag.appointment.repository.AppointmentRepository;
import com.alexburada.TimeTag.availability.mapper.WorkingHoursMapper;
import com.alexburada.TimeTag.availability.repository.WorkingHoursRepository;
import com.alexburada.TimeTag.breaks.dto.BreakResponse;
import com.alexburada.TimeTag.breaks.dto.CreateBreakRequest;
import com.alexburada.TimeTag.breaks.service.BreakService;
import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.business.repository.BusinessRepository;
import com.alexburada.TimeTag.employee.dto.EmployeeMembershipResponse;
import com.alexburada.TimeTag.employee.service.EmployeeSelfServiceImpl;
import com.alexburada.TimeTag.exception.EmployeeAccessException;
import com.alexburada.TimeTag.exception.EmployeeNotFoundException;
import com.alexburada.TimeTag.registration.entity.Employee;
import com.alexburada.TimeTag.registration.repository.EmployeeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmployeeSelfServiceTest {

    @Mock private EmployeeRepository employeeRepository;
    @Mock private BusinessRepository businessRepository;
    @Mock private WorkingHoursRepository workingHoursRepository;
    @Mock private WorkingHoursMapper workingHoursMapper;
    @Mock private AppointmentRepository appointmentRepository;
    @Mock private AppointmentMapper appointmentMapper;
    @Mock private BreakService breakService;

    @InjectMocks
    private EmployeeSelfServiceImpl service;

    private static final String EMAIL = "ana@acme.com";

    private UUID employeeId;
    private Employee employee;

    @BeforeEach
    void setUp() {
        employeeId = UUID.randomUUID();
        employee = Employee.builder()
                .id(employeeId).businessId(UUID.randomUUID()).email(EMAIL).name("Ana Pop").build();
    }

    @Test
    void getMyWorkingHours_recordBelongsToSomeoneElse_throwsAccess() {
        Employee other = Employee.builder().id(employeeId).email("someone.else@example.com").build();
        when(employeeRepository.findByIdAndActiveTrue(employeeId)).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> service.getMyWorkingHours(EMAIL, employeeId))
                .isInstanceOf(EmployeeAccessException.class);
        verify(workingHoursRepository, never()).findByEmployee_Id(any());
    }

    @Test
    void getMyWorkingHours_unknownEmployee_throwsNotFound() {
        when(employeeRepository.findByIdAndActiveTrue(employeeId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getMyWorkingHours(EMAIL, employeeId))
                .isInstanceOf(EmployeeNotFoundException.class);
    }

    @Test
    void createMyBreak_ownRecord_delegatesToBreakService() {
        CreateBreakRequest request = new CreateBreakRequest(
                Instant.parse("2026-06-22T09:00:00Z"), Instant.parse("2026-06-22T10:00:00Z"), "Lunch");
        BreakResponse expected = new BreakResponse(
                UUID.randomUUID(), employeeId, request.startTime(), request.endTime(), "Lunch");
        when(employeeRepository.findByIdAndActiveTrue(employeeId)).thenReturn(Optional.of(employee));
        when(breakService.createBreak(employeeId, request)).thenReturn(expected);

        BreakResponse result = service.createMyBreak(EMAIL, employeeId, request);

        assertThat(result).isEqualTo(expected);
        verify(breakService).createBreak(employeeId, request);
    }

    @Test
    void getMyMemberships_returnsActiveRecordsWithBusinessName() {
        UUID businessId = employee.getBusinessId();
        Business business = Business.builder().id(businessId).businessName("Acme Salon").build();
        when(employeeRepository.findByEmailIgnoreCaseAndActiveTrue(EMAIL)).thenReturn(List.of(employee));
        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));

        List<EmployeeMembershipResponse> result = service.getMyMemberships(EMAIL);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).employeeId()).isEqualTo(employeeId);
        assertThat(result.get(0).businessName()).isEqualTo("Acme Salon");
    }
}
