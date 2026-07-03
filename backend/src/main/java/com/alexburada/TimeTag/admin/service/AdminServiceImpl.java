package com.alexburada.TimeTag.admin.service;

import com.alexburada.TimeTag.account.AccountProperties;
import com.alexburada.TimeTag.account.enums.UserRole;
import com.alexburada.TimeTag.account.repository.UserAccountRepository;
import com.alexburada.TimeTag.admin.dto.AdminStatsResponse;
import com.alexburada.TimeTag.appointment.enums.AppointmentStatus;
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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

    private final AccountProperties accountProperties;
    private final CloudinaryService cloudinaryService;

    // Every repository, so we can count and clear each table.
    private final ReviewRepository reviewRepository;
    private final AppointmentRepository appointmentRepository;
    private final BreakBlockRepository breakBlockRepository;
    private final PhoneVerificationCodeRepository phoneVerificationCodeRepository;
    private final WorkingHoursRepository workingHoursRepository;
    private final EmployeeServiceRepository employeeServiceRepository;
    private final EmployeeRepository employeeRepository;
    private final PendingEmployeeRegistrationRepository pendingEmployeeRegistrationRepository;
    private final ServiceRepository serviceRepository;
    private final RegistrationTokenRepository registrationTokenRepository;
    private final UserAccountRepository userAccountRepository;
    private final BusinessRepository businessRepository;

    @Override
    @Transactional(readOnly = true)
    public AdminStatsResponse getStats() {
        return new AdminStatsResponse(
                businessRepository.count(),
                businessRepository.countByActiveTrue(),
                userAccountRepository.count(),
                userAccountRepository.countByRole(UserRole.OWNER),
                userAccountRepository.countByRole(UserRole.EMPLOYEE),
                userAccountRepository.countByRole(UserRole.CLIENT),
                appointmentRepository.count(),
                appointmentRepository.countByStatus(AppointmentStatus.CONFIRMED),
                appointmentRepository.countByStatus(AppointmentStatus.COMPLETED),
                appointmentRepository.countByStatus(AppointmentStatus.CANCELLED),
                serviceRepository.count(),
                reviewRepository.count());
    }

    @Override
    @Transactional
    public void deleteAllData(String requesterEmail) {
        verifyAdmin(requesterEmail);

        // Hard-delete every row, children -> parents to respect the foreign keys. Reviews and breaks
        // reference appointments/employees, so they go first — omitting reviews (as before) would make
        // the appointment delete fail on the review FK once any review exists.
        reviewRepository.deleteAllInBatch();
        appointmentRepository.deleteAllInBatch();
        breakBlockRepository.deleteAllInBatch();
        phoneVerificationCodeRepository.deleteAllInBatch();
        workingHoursRepository.deleteAllInBatch();
        employeeServiceRepository.deleteAllInBatch();
        employeeRepository.deleteAllInBatch();
        pendingEmployeeRegistrationRepository.deleteAllInBatch();
        serviceRepository.deleteAllInBatch();
        registrationTokenRepository.deleteAllInBatch();
        userAccountRepository.deleteAllInBatch();
        // deleteAll (not the batch variant) so Hibernate also clears the @ElementCollection gallery
        // table (business_gallery_images); a bulk "delete from business" would hit that table's FK.
        businessRepository.deleteAll();

        // Erase the external image data too: clear the Cloudinary upload folders' contents. Best-effort
        // (never throws), so the wipe still commits even if Cloudinary is unreachable.
        cloudinaryService.deleteAllUploads();

        log.warn("System data wipe completed by admin '{}'.", requesterEmail);
    }

    private void verifyAdmin(String email) {
        boolean isAdmin = accountProperties.getAdminEmails().stream()
                .anyMatch(allowed -> allowed.equalsIgnoreCase(email));
        if (!isAdmin) {
            throw new AdminAccessDeniedException("Only administrators can delete system data.");
        }
    }
}
