package com.alexburada.TimeTag.registration.service;

import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.business.repository.BusinessRepository;
import com.alexburada.TimeTag.exception.*;
import com.alexburada.TimeTag.registration.dto.*;
import com.alexburada.TimeTag.registration.entity.Employee;
import com.alexburada.TimeTag.registration.entity.PendingEmployeeRegistration;
import com.alexburada.TimeTag.registration.entity.RegistrationToken;
import com.alexburada.TimeTag.registration.enums.RegistrationStatus;
import com.alexburada.TimeTag.registration.mapper.RegistrationMapper;
import com.alexburada.TimeTag.registration.notification.EmailNotificationService;
import com.alexburada.TimeTag.registration.repository.EmployeeRepository;
import com.alexburada.TimeTag.registration.repository.PendingEmployeeRegistrationRepository;
import com.alexburada.TimeTag.registration.repository.RegistrationTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EmployeeRegistrationServiceImpl implements EmployeeRegistrationService {

    private final PendingEmployeeRegistrationRepository pendingRepo;
    private final RegistrationTokenRepository tokenRepository;
    private final EmployeeRepository employeeRepository;
    private final BusinessRepository businessRepository;
    private final RegistrationMapper registrationMapper;
    private final EmailNotificationService emailNotificationService;

    @Override
    @Transactional
    public PendingRegistrationResponse createPendingRegistration(CreatePendingRegistrationRequest request,
                                                                 String employeeEmail, String employeeName) {
        RegistrationToken token = tokenRepository.findByTokenValue(request.tokenValue())
                .orElseThrow(() -> new RegistrationTokenNotFoundException(
                        "Registration link is invalid or does not exist."));

        if (!token.isActive()) {
            throw new RegistrationTokenExhaustedException("This registration link has been deactivated.");
        }

        if (token.getUsedCount() >= token.getMaxUses()) {
            throw new RegistrationTokenExhaustedException(
                    "This registration link has reached its maximum number of uses.");
        }

        Business business = businessRepository.findById(token.getBusinessId())
                .orElseThrow(() -> new BusinessNotFoundException(
                        "The business associated with this link no longer exists."));

        // Identity comes from the verified Google token, so an email is always present. Checked
        // before consuming a token use so a rejected duplicate does not burn one allowed use.
        if (business.getOwnerEmail().equalsIgnoreCase(employeeEmail)) {
            throw new OwnerCannotRegisterAsEmployeeException(
                    "The business owner cannot register as an employee of their own business.");
        }
        if (employeeRepository.existsByBusinessIdAndEmailIgnoreCase(token.getBusinessId(), employeeEmail)) {
            throw new DuplicateRegistrationException("You are already an employee of this business.");
        }
        if (pendingRepo.existsByBusinessIdAndEmployeeEmailIgnoreCaseAndStatus(
                token.getBusinessId(), employeeEmail, RegistrationStatus.PENDING)) {
            throw new DuplicateRegistrationException(
                    "You already have a pending registration request for this business.");
        }

        // Google's name claim is normally present; fall back to the email so the NOT NULL
        // employeeName column is always satisfied.
        String resolvedName = (employeeName != null && !employeeName.isBlank()) ? employeeName : employeeEmail;

        PendingEmployeeRegistration pending = registrationMapper.toPendingEntity(
                token.getBusinessId(),
                token.getId(),
                resolvedName,
                request.employeeImage(),
                employeeEmail
        );
        PendingEmployeeRegistration saved = pendingRepo.save(pending);

        token.setUsedCount(token.getUsedCount() + 1);
        if (token.getUsedCount() >= token.getMaxUses()) {
            token.setActive(false);
        }
        tokenRepository.save(token);

        emailNotificationService.notifyOwnerPendingRegistration(
                business.getOwnerEmail(),
                business.getBusinessName(),
                resolvedName
        );

        return registrationMapper.toPendingResponse(saved);
    }

    @Override
    public List<PendingRegistrationResponse> getPendingRegistrations(UUID businessId, String ownerEmail,
                                                                      RegistrationStatus statusFilter) {
        Business business = businessRepository.findById(businessId)
                .orElseThrow(() -> new BusinessNotFoundException(
                        "Business with id '" + businessId + "' not found."));

        if (!business.getOwnerEmail().equalsIgnoreCase(ownerEmail)) {
            throw new BusinessOwnershipException("You do not have permission to view registrations for this business.");
        }

        List<PendingEmployeeRegistration> registrations = (statusFilter != null)
                ? pendingRepo.findByBusinessIdAndStatus(businessId, statusFilter)
                : pendingRepo.findByBusinessId(businessId);

        return registrations.stream()
                .map(registrationMapper::toPendingResponse)
                .toList();
    }

    @Override
    @Transactional
    public EmployeeResponse approveRegistration(UUID registrationId, String ownerEmail) {
        PendingEmployeeRegistration pending = pendingRepo.findById(registrationId)
                .orElseThrow(() -> new RegistrationNotFoundException(
                        "Registration with id '" + registrationId + "' not found."));

        Business business = businessRepository.findById(pending.getBusinessId())
                .orElseThrow(() -> new BusinessNotFoundException(
                        "Business with id '" + pending.getBusinessId() + "' not found."));

        if (!business.getOwnerEmail().equalsIgnoreCase(ownerEmail)) {
            throw new BusinessOwnershipException("You do not have permission to approve registrations for this business.");
        }

        if (pending.getStatus() != RegistrationStatus.PENDING) {
            throw new RegistrationAlreadyProcessedException(
                    "Registration '" + registrationId + "' has already been " + pending.getStatus().name().toLowerCase() + ".");
        }

        Employee employee = registrationMapper.toEmployeeEntity(pending);
        Employee savedEmployee = employeeRepository.save(employee);

        pending.setStatus(RegistrationStatus.APPROVED);
        pendingRepo.save(pending);

        emailNotificationService.notifyEmployeeApproved(
                pending.getEmployeeEmail(),
                pending.getEmployeeName(),
                business.getBusinessName()
        );

        return registrationMapper.toEmployeeResponse(savedEmployee);
    }

    @Override
    @Transactional
    public void rejectRegistration(UUID registrationId, String ownerEmail) {
        PendingEmployeeRegistration pending = pendingRepo.findById(registrationId)
                .orElseThrow(() -> new RegistrationNotFoundException(
                        "Registration with id '" + registrationId + "' not found."));

        Business business = businessRepository.findById(pending.getBusinessId())
                .orElseThrow(() -> new BusinessNotFoundException(
                        "Business with id '" + pending.getBusinessId() + "' not found."));

        if (!business.getOwnerEmail().equalsIgnoreCase(ownerEmail)) {
            throw new BusinessOwnershipException("You do not have permission to reject registrations for this business.");
        }

        if (pending.getStatus() != RegistrationStatus.PENDING) {
            throw new RegistrationAlreadyProcessedException(
                    "Registration '" + registrationId + "' has already been " + pending.getStatus().name().toLowerCase() + ".");
        }

        pending.setStatus(RegistrationStatus.REJECTED);
        pendingRepo.save(pending);

        emailNotificationService.notifyEmployeeRejected(
                pending.getEmployeeEmail(),
                pending.getEmployeeName(),
                business.getBusinessName()
        );
    }

    @Override
    @Transactional
    public BulkApproveResponse bulkApprove(BulkApproveRequest request, String ownerEmail) {
        Business business = businessRepository.findById(request.businessId())
                .orElseThrow(() -> new BusinessNotFoundException(
                        "Business with id '" + request.businessId() + "' not found."));

        if (!business.getOwnerEmail().equalsIgnoreCase(ownerEmail)) {
            throw new BusinessOwnershipException("You do not have permission to approve registrations for this business.");
        }

        // Fetch only registrations belonging to this business
        List<PendingEmployeeRegistration> registrations =
                pendingRepo.findByIdInAndBusinessId(request.registrationIds(), request.businessId());

        // Track which IDs were found
        List<UUID> foundIds = registrations.stream().map(PendingEmployeeRegistration::getId).toList();
        List<BulkApproveItemResult> results = new ArrayList<>();

        // Mark not-found IDs as failed
        for (UUID id : request.registrationIds()) {
            if (!foundIds.contains(id)) {
                results.add(BulkApproveItemResult.failed(id,
                        "Not found or does not belong to this business."));
            }
        }

        int approved = 0;
        int skipped = 0;

        for (PendingEmployeeRegistration pending : registrations) {
            if (pending.getStatus() != RegistrationStatus.PENDING) {
                results.add(BulkApproveItemResult.failed(pending.getId(),
                        "Already " + pending.getStatus().name().toLowerCase() + "."));
                skipped++;
                continue;
            }

            try {
                Employee employee = registrationMapper.toEmployeeEntity(pending);
                employeeRepository.save(employee);

                pending.setStatus(RegistrationStatus.APPROVED);
                pendingRepo.save(pending);

                emailNotificationService.notifyEmployeeApproved(
                        pending.getEmployeeEmail(),
                        pending.getEmployeeName(),
                        business.getBusinessName()
                );

                results.add(BulkApproveItemResult.ok(pending.getId()));
                approved++;
            } catch (Exception e) {
                results.add(BulkApproveItemResult.failed(pending.getId(),
                        "Unexpected error during approval: " + e.getMessage()));
                skipped++;
            }
        }

        return new BulkApproveResponse(request.registrationIds().size(), approved, skipped, results);
    }

    @Override
    @Transactional
    public BulkRejectResponse bulkReject(BulkRejectRequest request, String ownerEmail) {
        Business business = businessRepository.findById(request.businessId())
                .orElseThrow(() -> new BusinessNotFoundException(
                        "Business with id '" + request.businessId() + "' not found."));

        if (!business.getOwnerEmail().equalsIgnoreCase(ownerEmail)) {
            throw new BusinessOwnershipException("You do not have permission to reject registrations for this business.");
        }

        // Fetch only registrations belonging to this business
        List<PendingEmployeeRegistration> registrations =
                pendingRepo.findByIdInAndBusinessId(request.registrationIds(), request.businessId());

        // Track which IDs were found
        List<UUID> foundIds = registrations.stream().map(PendingEmployeeRegistration::getId).toList();
        List<BulkRejectItemResult> results = new ArrayList<>();

        // Mark not-found IDs as failed
        for (UUID id : request.registrationIds()) {
            if (!foundIds.contains(id)) {
                results.add(BulkRejectItemResult.failed(id,
                        "Not found or does not belong to this business."));
            }
        }

        int rejected = 0;
        int skipped = 0;

        for (PendingEmployeeRegistration pending : registrations) {
            if (pending.getStatus() != RegistrationStatus.PENDING) {
                results.add(BulkRejectItemResult.failed(pending.getId(),
                        "Already " + pending.getStatus().name().toLowerCase() + "."));
                skipped++;
                continue;
            }

            try {
                pending.setStatus(RegistrationStatus.REJECTED);
                pendingRepo.save(pending);

                emailNotificationService.notifyEmployeeRejected(
                        pending.getEmployeeEmail(),
                        pending.getEmployeeName(),
                        business.getBusinessName()
                );

                results.add(BulkRejectItemResult.ok(pending.getId()));
                rejected++;
            } catch (Exception e) {
                results.add(BulkRejectItemResult.failed(pending.getId(),
                        "Unexpected error during rejection: " + e.getMessage()));
                skipped++;
            }
        }

        return new BulkRejectResponse(request.registrationIds().size(), rejected, skipped, results);
    }
}

