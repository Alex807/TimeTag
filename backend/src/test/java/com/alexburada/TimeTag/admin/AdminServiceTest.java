package com.alexburada.TimeTag.admin;

import com.alexburada.TimeTag.account.AccountProperties;
import com.alexburada.TimeTag.account.repository.UserAccountRepository;
import com.alexburada.TimeTag.admin.service.AdminServiceImpl;
import com.alexburada.TimeTag.appointment.repository.AppointmentRepository;
import com.alexburada.TimeTag.availability.repository.WorkingHoursRepository;
import com.alexburada.TimeTag.breaks.repository.BreakBlockRepository;
import com.alexburada.TimeTag.business.repository.BusinessRepository;
import com.alexburada.TimeTag.cloudinary.CloudinaryService;
import com.alexburada.TimeTag.exception.AdminAccessDeniedException;
import com.alexburada.TimeTag.offering.repository.EmployeeServiceRepository;
import com.alexburada.TimeTag.offering.repository.ServiceRepository;
import com.alexburada.TimeTag.phoneverification.repository.PhoneVerificationCodeRepository;
import com.alexburada.TimeTag.registration.repository.EmployeeRepository;
import com.alexburada.TimeTag.registration.repository.PendingEmployeeRegistrationRepository;
import com.alexburada.TimeTag.registration.repository.RegistrationTokenRepository;
import com.alexburada.TimeTag.review.repository.ReviewRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock AccountProperties accountProperties;
    @Mock CloudinaryService cloudinaryService;
    @Mock ReviewRepository reviewRepository;
    @Mock AppointmentRepository appointmentRepository;
    @Mock BreakBlockRepository breakBlockRepository;
    @Mock PhoneVerificationCodeRepository phoneVerificationCodeRepository;
    @Mock WorkingHoursRepository workingHoursRepository;
    @Mock EmployeeServiceRepository employeeServiceRepository;
    @Mock EmployeeRepository employeeRepository;
    @Mock PendingEmployeeRegistrationRepository pendingEmployeeRegistrationRepository;
    @Mock ServiceRepository serviceRepository;
    @Mock RegistrationTokenRepository registrationTokenRepository;
    @Mock UserAccountRepository userAccountRepository;
    @Mock BusinessRepository businessRepository;

    @InjectMocks AdminServiceImpl adminService;

    @Test
    void deleteAllData_nonAdmin_throwsAndDeletesNothing() {
        when(accountProperties.getAdminEmails()).thenReturn(List.of("admin@example.com"));

        assertThatThrownBy(() -> adminService.deleteAllData("intruder@example.com"))
                .isInstanceOf(AdminAccessDeniedException.class);

        verifyNoInteractions(
                reviewRepository, appointmentRepository, breakBlockRepository, phoneVerificationCodeRepository,
                workingHoursRepository, employeeServiceRepository, employeeRepository,
                pendingEmployeeRegistrationRepository, serviceRepository, registrationTokenRepository,
                userAccountRepository, businessRepository, cloudinaryService);
    }

    @Test
    void deleteAllData_admin_clearsEveryTableAndCloudinary() {
        // Case-insensitive match against the allowlist.
        when(accountProperties.getAdminEmails()).thenReturn(List.of("Admin@Example.com"));

        adminService.deleteAllData("admin@example.com");

        verify(reviewRepository).deleteAllInBatch();
        verify(appointmentRepository).deleteAllInBatch();
        verify(breakBlockRepository).deleteAllInBatch();
        verify(phoneVerificationCodeRepository).deleteAllInBatch();
        verify(workingHoursRepository).deleteAllInBatch();
        verify(employeeServiceRepository).deleteAllInBatch();
        verify(employeeRepository).deleteAllInBatch();
        verify(pendingEmployeeRegistrationRepository).deleteAllInBatch();
        verify(serviceRepository).deleteAllInBatch();
        verify(registrationTokenRepository).deleteAllInBatch();
        verify(userAccountRepository).deleteAllInBatch();
        verify(businessRepository).deleteAll();
        verify(cloudinaryService).deleteAllUploads();
    }
}
