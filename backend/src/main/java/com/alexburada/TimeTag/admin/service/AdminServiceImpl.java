package com.alexburada.TimeTag.admin.service;

import com.alexburada.TimeTag.account.AccountProperties;
import com.alexburada.TimeTag.account.repository.UserAccountRepository;
import com.alexburada.TimeTag.appointment.repository.AppointmentRepository;
import com.alexburada.TimeTag.availability.repository.WorkingHoursRepository;
import com.alexburada.TimeTag.business.repository.BusinessRepository;
import com.alexburada.TimeTag.cloudinary.CloudinaryService;
import com.alexburada.TimeTag.exception.AdminAccessDeniedException;
import com.alexburada.TimeTag.offering.repository.EmployeeServiceRepository;
import com.alexburada.TimeTag.offering.repository.ServiceRepository;
import com.alexburada.TimeTag.phoneverification.repository.PhoneVerificationCodeRepository;
import com.alexburada.TimeTag.registration.repository.EmployeeRepository;
import com.alexburada.TimeTag.registration.repository.PendingEmployeeRegistrationRepository;
import com.alexburada.TimeTag.registration.repository.RegistrationTokenRepository;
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

    // Every repository, so we can clear each table.
    private final AppointmentRepository appointmentRepository;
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
    @Transactional
    public void deleteAllData(String requesterEmail) {
        verifyAdmin(requesterEmail);

        // Delete ROWS only (deleteAllInBatch issues a single DELETE per table) — tables, columns and
        // constraints are preserved. Order is children -> parents to respect the foreign keys.
        appointmentRepository.deleteAllInBatch();
        phoneVerificationCodeRepository.deleteAllInBatch();
        workingHoursRepository.deleteAllInBatch();
        employeeServiceRepository.deleteAllInBatch();
        employeeRepository.deleteAllInBatch();
        pendingEmployeeRegistrationRepository.deleteAllInBatch();
        serviceRepository.deleteAllInBatch();
        registrationTokenRepository.deleteAllInBatch();
        userAccountRepository.deleteAllInBatch();
        businessRepository.deleteAllInBatch();

        // Clear the Cloudinary upload folders' contents. Runs only after every delete succeeded, and
        // is best-effort (never throws), so the transaction still commits even if Cloudinary is down.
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
