package com.alexburada.TimeTag.availability;

import com.alexburada.TimeTag.availability.dto.WeeklyScheduleRequest;
import com.alexburada.TimeTag.availability.dto.WorkingHoursResponse;
import com.alexburada.TimeTag.availability.dto.WorkingHoursUpsertRequest;
import com.alexburada.TimeTag.availability.entity.WorkingHours;
import com.alexburada.TimeTag.availability.mapper.WorkingHoursMapper;
import com.alexburada.TimeTag.availability.repository.WorkingHoursRepository;
import com.alexburada.TimeTag.availability.service.AvailabilityServiceImpl;
import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.business.enums.BusinessCategory;
import com.alexburada.TimeTag.business.enums.SupportedCurrency;
import com.alexburada.TimeTag.business.repository.BusinessRepository;
import com.alexburada.TimeTag.exception.BusinessOwnershipException;
import com.alexburada.TimeTag.exception.EmployeeNotFoundException;
import com.alexburada.TimeTag.exception.InvalidWorkingHoursException;
import com.alexburada.TimeTag.registration.entity.Employee;
import com.alexburada.TimeTag.registration.repository.EmployeeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AvailabilityServiceTest {

    @Mock
    private WorkingHoursRepository workingHoursRepository;
    @Mock
    private EmployeeRepository employeeRepository;
    @Mock
    private BusinessRepository businessRepository;
    @Mock
    private WorkingHoursMapper workingHoursMapper;

    @InjectMocks
    private AvailabilityServiceImpl service;

    private static final String OWNER = "owner@example.com";
    private static final LocalTime NINE = LocalTime.of(9, 0);
    private static final LocalTime FIVE = LocalTime.of(17, 0);

    private UUID businessId;
    private UUID employeeId;
    private Business business;
    private Employee employee;

    @BeforeEach
    void setUp() {
        businessId = UUID.randomUUID();
        employeeId = UUID.randomUUID();

        business = Business.builder()
                .id(businessId)
                .ownerEmail(OWNER)
                .businessName("Acme Salon")
                .primaryEmail("contact@acme.com")
                .primaryPhoneNumber("0700000000")
                .businessCategory(BusinessCategory.BEAUTY)
                .currency(SupportedCurrency.RON)
                .build();

        employee = Employee.builder()
                .id(employeeId)
                .businessId(businessId)
                .name("Ana Pop")
                .build();
    }

    @Test
    void getSchedule_succeeds() {
        WorkingHours monday = WorkingHours.builder()
                .id(UUID.randomUUID()).employee(employee).dayOfWeek(DayOfWeek.MONDAY)
                .startTime(NINE).endTime(FIVE).build();

        when(employeeRepository.findById(employeeId)).thenReturn(Optional.of(employee));
        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));
        when(workingHoursRepository.findByEmployee_Id(employeeId)).thenReturn(List.of(monday));
        when(workingHoursMapper.toResponse(monday)).thenReturn(
                new WorkingHoursResponse(monday.getId(), employeeId, DayOfWeek.MONDAY, NINE, FIVE));

        List<WorkingHoursResponse> result = service.getSchedule(employeeId, OWNER);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).dayOfWeek()).isEqualTo(DayOfWeek.MONDAY);
    }

    @Test
    void getSchedule_employeeNotFound_throws() {
        when(employeeRepository.findById(employeeId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getSchedule(employeeId, OWNER))
                .isInstanceOf(EmployeeNotFoundException.class);
    }

    @Test
    void getSchedule_wrongOwner_throws() {
        when(employeeRepository.findById(employeeId)).thenReturn(Optional.of(employee));
        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));

        assertThatThrownBy(() -> service.getSchedule(employeeId, "hacker@evil.com"))
                .isInstanceOf(BusinessOwnershipException.class);
    }

    @Test
    void setSchedule_replacesSchedule_succeeds() {
        WorkingHoursUpsertRequest mon = new WorkingHoursUpsertRequest(DayOfWeek.MONDAY, NINE, FIVE);
        WorkingHoursUpsertRequest tue = new WorkingHoursUpsertRequest(DayOfWeek.TUESDAY, NINE, FIVE);
        WeeklyScheduleRequest request = new WeeklyScheduleRequest(List.of(mon, tue));

        WorkingHours whMon = WorkingHours.builder().id(UUID.randomUUID()).employee(employee)
                .dayOfWeek(DayOfWeek.MONDAY).startTime(NINE).endTime(FIVE).build();
        WorkingHours whTue = WorkingHours.builder().id(UUID.randomUUID()).employee(employee)
                .dayOfWeek(DayOfWeek.TUESDAY).startTime(NINE).endTime(FIVE).build();

        when(employeeRepository.findById(employeeId)).thenReturn(Optional.of(employee));
        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));
        when(workingHoursMapper.toEntity(eq(employee), any(WorkingHoursUpsertRequest.class)))
                .thenReturn(whMon, whTue);
        when(workingHoursRepository.saveAll(anyList())).thenReturn(List.of(whMon, whTue));
        when(workingHoursMapper.toResponse(whMon)).thenReturn(
                new WorkingHoursResponse(whMon.getId(), employeeId, DayOfWeek.MONDAY, NINE, FIVE));
        when(workingHoursMapper.toResponse(whTue)).thenReturn(
                new WorkingHoursResponse(whTue.getId(), employeeId, DayOfWeek.TUESDAY, NINE, FIVE));

        List<WorkingHoursResponse> result = service.setSchedule(employeeId, OWNER, request);

        assertThat(result).hasSize(2);
        verify(workingHoursRepository).deleteByEmployee_Id(employeeId);
        verify(workingHoursRepository).saveAll(anyList());
    }

    @Test
    void setSchedule_startNotBeforeEnd_throws() {
        WorkingHoursUpsertRequest bad = new WorkingHoursUpsertRequest(DayOfWeek.MONDAY, FIVE, NINE);
        WeeklyScheduleRequest request = new WeeklyScheduleRequest(List.of(bad));

        when(employeeRepository.findById(employeeId)).thenReturn(Optional.of(employee));
        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));

        assertThatThrownBy(() -> service.setSchedule(employeeId, OWNER, request))
                .isInstanceOf(InvalidWorkingHoursException.class);
        verify(workingHoursRepository, never()).deleteByEmployee_Id(any());
        verify(workingHoursRepository, never()).saveAll(anyList());
    }

    @Test
    void setSchedule_duplicateDay_throws() {
        WorkingHoursUpsertRequest mon1 = new WorkingHoursUpsertRequest(DayOfWeek.MONDAY, NINE, FIVE);
        WorkingHoursUpsertRequest mon2 = new WorkingHoursUpsertRequest(DayOfWeek.MONDAY, NINE, FIVE);
        WeeklyScheduleRequest request = new WeeklyScheduleRequest(List.of(mon1, mon2));

        when(employeeRepository.findById(employeeId)).thenReturn(Optional.of(employee));
        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));

        assertThatThrownBy(() -> service.setSchedule(employeeId, OWNER, request))
                .isInstanceOf(InvalidWorkingHoursException.class);
        verify(workingHoursRepository, never()).saveAll(anyList());
    }

    @Test
    void setSchedule_wrongOwner_throws() {
        WeeklyScheduleRequest request = new WeeklyScheduleRequest(
                List.of(new WorkingHoursUpsertRequest(DayOfWeek.MONDAY, NINE, FIVE)));

        when(employeeRepository.findById(employeeId)).thenReturn(Optional.of(employee));
        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));

        assertThatThrownBy(() -> service.setSchedule(employeeId, "hacker@evil.com", request))
                .isInstanceOf(BusinessOwnershipException.class);
        verify(workingHoursRepository, never()).deleteByEmployee_Id(any());
    }
}
