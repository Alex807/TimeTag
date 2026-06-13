package com.alexburada.TimeTag.registration.service;

import com.alexburada.TimeTag.registration.dto.*;
import com.alexburada.TimeTag.registration.enums.RegistrationStatus;

import java.util.List;
import java.util.UUID;

public interface EmployeeRegistrationService {

    PendingRegistrationResponse createPendingRegistration(CreatePendingRegistrationRequest request);

    List<PendingRegistrationResponse> getPendingRegistrations(UUID businessId, String ownerEmail, RegistrationStatus statusFilter);

    EmployeeResponse approveRegistration(UUID registrationId, String ownerEmail);

    void rejectRegistration(UUID registrationId, String ownerEmail);

    BulkApproveResponse bulkApprove(BulkApproveRequest request);

    BulkRejectResponse bulkReject(BulkRejectRequest request);
}

