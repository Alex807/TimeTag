package com.alexburada.TimeTag.availability.service;

import com.alexburada.TimeTag.availability.dto.WeeklyScheduleRequest;
import com.alexburada.TimeTag.availability.dto.WorkingHoursResponse;
import com.alexburada.TimeTag.availability.entity.WorkingHours;
import com.alexburada.TimeTag.availability.mapper.WorkingHoursMapper;
import com.alexburada.TimeTag.availability.repository.WorkingHoursRepository;
import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.business.repository.BusinessRepository;
import com.alexburada.TimeTag.exception.BusinessNotFoundException;
import com.alexburada.TimeTag.exception.BusinessOwnershipException;
import com.alexburada.TimeTag.exception.EmployeeNotFoundException;
import com.alexburada.TimeTag.exception.InvalidWorkingHoursException;
import com.alexburada.TimeTag.registration.entity.Employee;
import com.alexburada.TimeTag.registration.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AvailabilityServiceImpl implements AvailabilityService {

    private final WorkingHoursRepository workingHoursRepository;
    private final EmployeeRepository employeeRepository;
    private final BusinessRepository businessRepository;
    private final WorkingHoursMapper workingHoursMapper;

    @Override
    public List<WorkingHoursResponse> getSchedule(UUID employeeId, String ownerEmail) {
        verifyEmployeeOwnership(employeeId, ownerEmail);

        return workingHoursRepository.findByEmployee_Id(employeeId)
                .stream()
                .sorted(Comparator.comparing(WorkingHours::getDayOfWeek))
                .map(workingHoursMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public List<WorkingHoursResponse> setSchedule(UUID employeeId, String ownerEmail, WeeklyScheduleRequest request) {
        Employee employee = verifyEmployeeOwnership(employeeId, ownerEmail);

        // Validate: start strictly before end, and no day appears twice.
        EnumSet<DayOfWeek> seenDays = EnumSet.noneOf(DayOfWeek.class);
        request.days().forEach(day -> {
            if (!day.startTime().isBefore(day.endTime())) {
                throw new InvalidWorkingHoursException(
                        "Start time must be before end time for " + day.dayOfWeek() + ".");
            }
            if (!seenDays.add(day.dayOfWeek())) {
                throw new InvalidWorkingHoursException(
                        "Duplicate entry for " + day.dayOfWeek() + ".");
            }
        });

        // Replace the whole week: clear existing rows, then insert the provided days.
        // Flush the delete before inserting so the (employee, day) unique constraint never clashes.
        workingHoursRepository.deleteByEmployee_Id(employeeId);
        workingHoursRepository.flush();

        List<WorkingHours> toSave = request.days().stream()
                .map(day -> workingHoursMapper.toEntity(employee, day))
                .toList();
        List<WorkingHours> saved = workingHoursRepository.saveAll(toSave);

        return saved.stream()
                .sorted(Comparator.comparing(WorkingHours::getDayOfWeek))
                .map(workingHoursMapper::toResponse)
                .toList();
    }

    /**
     * Loads the employee and verifies the caller owns the business the employee belongs to.
     * Employee references its business by raw UUID (legacy), so we resolve the business separately.
     */
    private Employee verifyEmployeeOwnership(UUID employeeId, String ownerEmail) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new EmployeeNotFoundException(
                        "Employee with id '" + employeeId + "' not found."));

        Business business = businessRepository.findById(employee.getBusinessId())
                .orElseThrow(() -> new BusinessNotFoundException(
                        "Business with id '" + employee.getBusinessId() + "' not found."));

        if (!business.getOwnerEmail().equalsIgnoreCase(ownerEmail)) {
            throw new BusinessOwnershipException(
                    "You do not have permission to manage this employee's schedule.");
        }
        return employee;
    }
}
