package com.alexburada.TimeTag.registration;

import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.business.enums.BusinessCategory;
import com.alexburada.TimeTag.business.enums.SupportedCurrency;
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
import com.alexburada.TimeTag.registration.service.EmployeeRegistrationServiceImpl;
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
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmployeeRegistrationServiceTest {

    @Mock
    private PendingEmployeeRegistrationRepository pendingRepo;
    @Mock
    private RegistrationTokenRepository tokenRepository;
    @Mock
    private EmployeeRepository employeeRepository;
    @Mock
    private BusinessRepository businessRepository;
    @Mock
    private RegistrationMapper registrationMapper;
    @Mock
    private EmailNotificationService emailNotificationService;

    @InjectMocks
    private EmployeeRegistrationServiceImpl service;

    private UUID businessId;
    private UUID tokenId;
    private UUID registrationId;
    private Business business;
    private RegistrationToken activeToken;
    private PendingEmployeeRegistration pendingRegistration;

    @BeforeEach
    void setUp() {
        businessId = UUID.randomUUID();
        tokenId = UUID.randomUUID();
        registrationId = UUID.randomUUID();

        business = Business.builder()
                .id(businessId)
                .ownerEmail("owner@example.com")
                .businessName("Acme Corp")
                .primaryEmail("contact@acme.com")
                .primaryPhoneNumber("0700000000")
                .businessCategory(BusinessCategory.RESTAURANT)
                .currency(SupportedCurrency.USD)
                .build();

        activeToken = RegistrationToken.builder()
                .id(tokenId)
                .businessId(businessId)
                .tokenValue("test-token-value")
                .maxUses(5)
                .usedCount(0)
                .active(true)
                .createdAt(Instant.now())
                .build();

        pendingRegistration = PendingEmployeeRegistration.builder()
                .id(registrationId)
                .businessId(businessId)
                .registrationTokenId(tokenId)
                .employeeName("John Doe")
                .employeeImage("https://example.com/img.jpg")
                .employeeEmail("john@example.com")
                .status(RegistrationStatus.PENDING)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
    }

    // ─── createPendingRegistration ────────────────────────────────────────────

    @Test
    void createPendingRegistration_succeeds() {
        CreatePendingRegistrationRequest request = new CreatePendingRegistrationRequest(
                "test-token-value", "John Doe", "https://img.url", "john@example.com");

        when(tokenRepository.findByTokenValue("test-token-value")).thenReturn(Optional.of(activeToken));
        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));
        when(registrationMapper.toPendingEntity(any(), any(), any(), any(), any()))
                .thenReturn(pendingRegistration);
        when(pendingRepo.save(pendingRegistration)).thenReturn(pendingRegistration);
        when(tokenRepository.save(activeToken)).thenReturn(activeToken);
        when(registrationMapper.toPendingResponse(pendingRegistration))
                .thenReturn(new PendingRegistrationResponse(registrationId, businessId, tokenId,
                        "John Doe", "https://img.url", "john@example.com",
                        RegistrationStatus.PENDING, Instant.now(), Instant.now()));

        PendingRegistrationResponse response = service.createPendingRegistration(request);

        assertThat(response).isNotNull();
        assertThat(response.employeeName()).isEqualTo("John Doe");
        assertThat(response.status()).isEqualTo(RegistrationStatus.PENDING);
        verify(emailNotificationService).notifyOwnerPendingRegistration(
                eq("owner@example.com"), eq("Acme Corp"), eq("John Doe"));
        verify(tokenRepository).save(activeToken);
        assertThat(activeToken.getUsedCount()).isEqualTo(1);
    }

    @Test
    void createPendingRegistration_tokenNotFound_throws() {
        when(tokenRepository.findByTokenValue(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createPendingRegistration(
                new CreatePendingRegistrationRequest("bad-token", "Jane", null, null)))
                .isInstanceOf(RegistrationTokenNotFoundException.class);
    }

    @Test
    void createPendingRegistration_tokenInactive_throws() {
        activeToken.setActive(false);
        when(tokenRepository.findByTokenValue("test-token-value")).thenReturn(Optional.of(activeToken));

        assertThatThrownBy(() -> service.createPendingRegistration(
                new CreatePendingRegistrationRequest("test-token-value", "Jane", null, null)))
                .isInstanceOf(RegistrationTokenExhaustedException.class)
                .hasMessageContaining("deactivated");
    }

    @Test
    void createPendingRegistration_tokenExhausted_throws() {
        activeToken.setUsedCount(5); // usedCount >= maxUses
        when(tokenRepository.findByTokenValue("test-token-value")).thenReturn(Optional.of(activeToken));

        assertThatThrownBy(() -> service.createPendingRegistration(
                new CreatePendingRegistrationRequest("test-token-value", "Jane", null, null)))
                .isInstanceOf(RegistrationTokenExhaustedException.class)
                .hasMessageContaining("maximum number of uses");
    }

    @Test
    void createPendingRegistration_lastUse_deactivatesToken() {
        activeToken.setUsedCount(4); // one more use reaches maxUses=5
        when(tokenRepository.findByTokenValue("test-token-value")).thenReturn(Optional.of(activeToken));
        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));
        when(registrationMapper.toPendingEntity(any(), any(), any(), any(), any()))
                .thenReturn(pendingRegistration);
        when(pendingRepo.save(any())).thenReturn(pendingRegistration);
        when(tokenRepository.save(any())).thenReturn(activeToken);
        when(registrationMapper.toPendingResponse(any())).thenReturn(
                new PendingRegistrationResponse(registrationId, businessId, tokenId,
                        "John Doe", null, null, RegistrationStatus.PENDING, Instant.now(), Instant.now()));

        service.createPendingRegistration(
                new CreatePendingRegistrationRequest("test-token-value", "John Doe", null, null));

        assertThat(activeToken.getUsedCount()).isEqualTo(5);
        assertThat(activeToken.isActive()).isFalse();
    }

    @Test
    void createPendingRegistration_ownerEmail_throwsAndDoesNotConsumeUse() {
        // Owner email matches the business owner (case-insensitive) -> must be rejected.
        CreatePendingRegistrationRequest request = new CreatePendingRegistrationRequest(
                "test-token-value", "The Owner", null, "OWNER@EXAMPLE.COM");

        when(tokenRepository.findByTokenValue("test-token-value")).thenReturn(Optional.of(activeToken));
        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));

        assertThatThrownBy(() -> service.createPendingRegistration(request))
                .isInstanceOf(OwnerCannotRegisterAsEmployeeException.class)
                .hasMessageContaining("owner");

        verify(pendingRepo, never()).save(any());
        verify(tokenRepository, never()).save(any());
        assertThat(activeToken.getUsedCount()).isEqualTo(0);
    }

    @Test
    void createPendingRegistration_alreadyEmployee_throwsAndDoesNotConsumeUse() {
        CreatePendingRegistrationRequest request = new CreatePendingRegistrationRequest(
                "test-token-value", "John Doe", null, "john@example.com");

        when(tokenRepository.findByTokenValue("test-token-value")).thenReturn(Optional.of(activeToken));
        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));
        when(employeeRepository.existsByBusinessIdAndEmailIgnoreCase(businessId, "john@example.com"))
                .thenReturn(true);

        assertThatThrownBy(() -> service.createPendingRegistration(request))
                .isInstanceOf(DuplicateRegistrationException.class)
                .hasMessageContaining("already an employee");

        verify(pendingRepo, never()).save(any());
        verify(tokenRepository, never()).save(any());
        assertThat(activeToken.getUsedCount()).isEqualTo(0);
        assertThat(activeToken.isActive()).isTrue();
    }

    @Test
    void createPendingRegistration_alreadyPending_throwsAndDoesNotConsumeUse() {
        CreatePendingRegistrationRequest request = new CreatePendingRegistrationRequest(
                "test-token-value", "John Doe", null, "john@example.com");

        when(tokenRepository.findByTokenValue("test-token-value")).thenReturn(Optional.of(activeToken));
        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));
        when(employeeRepository.existsByBusinessIdAndEmailIgnoreCase(businessId, "john@example.com"))
                .thenReturn(false);
        when(pendingRepo.existsByBusinessIdAndEmployeeEmailIgnoreCaseAndStatus(
                businessId, "john@example.com", RegistrationStatus.PENDING)).thenReturn(true);

        assertThatThrownBy(() -> service.createPendingRegistration(request))
                .isInstanceOf(DuplicateRegistrationException.class)
                .hasMessageContaining("pending registration request");

        verify(pendingRepo, never()).save(any());
        verify(tokenRepository, never()).save(any());
        assertThat(activeToken.getUsedCount()).isEqualTo(0);
    }

    // ─── getPendingRegistrations ──────────────────────────────────────────────

    @Test
    void getPendingRegistrations_returnsAll_whenNoFilter() {
        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));
        when(pendingRepo.findByBusinessId(businessId)).thenReturn(List.of(pendingRegistration));
        when(registrationMapper.toPendingResponse(pendingRegistration)).thenReturn(
                new PendingRegistrationResponse(registrationId, businessId, tokenId,
                        "John Doe", null, null, RegistrationStatus.PENDING, Instant.now(), Instant.now()));

        List<PendingRegistrationResponse> results =
                service.getPendingRegistrations(businessId, "owner@example.com", null);

        assertThat(results).hasSize(1);
    }

    @Test
    void getPendingRegistrations_filtersbyStatus() {
        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));
        when(pendingRepo.findByBusinessIdAndStatus(businessId, RegistrationStatus.PENDING))
                .thenReturn(List.of(pendingRegistration));
        when(registrationMapper.toPendingResponse(pendingRegistration)).thenReturn(
                new PendingRegistrationResponse(registrationId, businessId, tokenId,
                        "John Doe", null, null, RegistrationStatus.PENDING, Instant.now(), Instant.now()));

        List<PendingRegistrationResponse> results =
                service.getPendingRegistrations(businessId, "owner@example.com", RegistrationStatus.PENDING);

        assertThat(results).hasSize(1);
        verify(pendingRepo).findByBusinessIdAndStatus(businessId, RegistrationStatus.PENDING);
    }

    @Test
    void getPendingRegistrations_wrongOwner_throws() {
        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));

        assertThatThrownBy(() ->
                service.getPendingRegistrations(businessId, "hacker@evil.com", null))
                .isInstanceOf(BusinessOwnershipException.class);
    }

    // ─── approveRegistration ──────────────────────────────────────────────────

    @Test
    void approveRegistration_succeeds() {
        Employee employee = Employee.builder()
                .id(UUID.randomUUID())
                .businessId(businessId)
                .pendingRegistrationId(registrationId)
                .name("John Doe")
                .email("john@example.com")
                .createdAt(Instant.now())
                .build();

        when(pendingRepo.findById(registrationId)).thenReturn(Optional.of(pendingRegistration));
        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));
        when(registrationMapper.toEmployeeEntity(pendingRegistration)).thenReturn(employee);
        when(employeeRepository.save(employee)).thenReturn(employee);
        when(pendingRepo.save(pendingRegistration)).thenReturn(pendingRegistration);
        when(registrationMapper.toEmployeeResponse(employee)).thenReturn(
                new EmployeeResponse(employee.getId(), businessId, "John Doe", null, "john@example.com", Instant.now()));

        EmployeeResponse result = service.approveRegistration(registrationId, "owner@example.com");

        assertThat(result.name()).isEqualTo("John Doe");
        assertThat(pendingRegistration.getStatus()).isEqualTo(RegistrationStatus.APPROVED);
        verify(employeeRepository).save(employee);
        verify(emailNotificationService).notifyEmployeeApproved(
                eq("john@example.com"), eq("John Doe"), eq("Acme Corp"));
    }

    @Test
    void approveRegistration_alreadyApproved_throws() {
        pendingRegistration.setStatus(RegistrationStatus.APPROVED);
        when(pendingRepo.findById(registrationId)).thenReturn(Optional.of(pendingRegistration));
        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));

        assertThatThrownBy(() -> service.approveRegistration(registrationId, "owner@example.com"))
                .isInstanceOf(RegistrationAlreadyProcessedException.class)
                .hasMessageContaining("approved");
    }

    @Test
    void approveRegistration_alreadyRejected_throws() {
        pendingRegistration.setStatus(RegistrationStatus.REJECTED);
        when(pendingRepo.findById(registrationId)).thenReturn(Optional.of(pendingRegistration));
        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));

        assertThatThrownBy(() -> service.approveRegistration(registrationId, "owner@example.com"))
                .isInstanceOf(RegistrationAlreadyProcessedException.class)
                .hasMessageContaining("rejected");
    }

    @Test
    void approveRegistration_wrongOwner_throws() {
        when(pendingRepo.findById(registrationId)).thenReturn(Optional.of(pendingRegistration));
        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));

        assertThatThrownBy(() -> service.approveRegistration(registrationId, "hacker@evil.com"))
                .isInstanceOf(BusinessOwnershipException.class);
    }

    // ─── rejectRegistration ───────────────────────────────────────────────────

    @Test
    void rejectRegistration_succeeds() {
        when(pendingRepo.findById(registrationId)).thenReturn(Optional.of(pendingRegistration));
        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));
        when(pendingRepo.save(pendingRegistration)).thenReturn(pendingRegistration);

        service.rejectRegistration(registrationId, "owner@example.com");

        assertThat(pendingRegistration.getStatus()).isEqualTo(RegistrationStatus.REJECTED);
        verify(emailNotificationService).notifyEmployeeRejected(
                eq("john@example.com"), eq("John Doe"), eq("Acme Corp"));
    }

    @Test
    void rejectRegistration_alreadyProcessed_throws() {
        pendingRegistration.setStatus(RegistrationStatus.APPROVED);
        when(pendingRepo.findById(registrationId)).thenReturn(Optional.of(pendingRegistration));
        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));

        assertThatThrownBy(() -> service.rejectRegistration(registrationId, "owner@example.com"))
                .isInstanceOf(RegistrationAlreadyProcessedException.class);
    }

    // ─── bulkApprove ──────────────────────────────────────────────────────────

    @Test
    void bulkApprove_approvesAllPending() {
        UUID reg2Id = UUID.randomUUID();
        PendingEmployeeRegistration pending2 = PendingEmployeeRegistration.builder()
                .id(reg2Id)
                .businessId(businessId)
                .registrationTokenId(tokenId)
                .employeeName("Jane Smith")
                .employeeEmail("jane@example.com")
                .status(RegistrationStatus.PENDING)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        BulkApproveRequest request = new BulkApproveRequest(
                businessId, "owner@example.com", List.of(registrationId, reg2Id));

        Employee emp1 = Employee.builder().id(UUID.randomUUID()).businessId(businessId)
                .pendingRegistrationId(registrationId).name("John Doe").build();
        Employee emp2 = Employee.builder().id(UUID.randomUUID()).businessId(businessId)
                .pendingRegistrationId(reg2Id).name("Jane Smith").build();

        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));
        when(pendingRepo.findByIdInAndBusinessId(List.of(registrationId, reg2Id), businessId))
                .thenReturn(List.of(pendingRegistration, pending2));
        when(registrationMapper.toEmployeeEntity(pendingRegistration)).thenReturn(emp1);
        when(registrationMapper.toEmployeeEntity(pending2)).thenReturn(emp2);
        when(employeeRepository.save(emp1)).thenReturn(emp1);
        when(employeeRepository.save(emp2)).thenReturn(emp2);
        when(pendingRepo.save(any())).thenReturn(pendingRegistration);

        BulkApproveResponse result = service.bulkApprove(request);

        assertThat(result.totalRequested()).isEqualTo(2);
        assertThat(result.approved()).isEqualTo(2);
        assertThat(result.skipped()).isEqualTo(0);
        assertThat(result.results()).allMatch(BulkApproveItemResult::success);
    }

    @Test
    void bulkApprove_skipsNonPendingRegistrations() {
        pendingRegistration.setStatus(RegistrationStatus.APPROVED);

        BulkApproveRequest request = new BulkApproveRequest(
                businessId, "owner@example.com", List.of(registrationId));

        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));
        when(pendingRepo.findByIdInAndBusinessId(List.of(registrationId), businessId))
                .thenReturn(List.of(pendingRegistration));

        BulkApproveResponse result = service.bulkApprove(request);

        assertThat(result.approved()).isEqualTo(0);
        assertThat(result.skipped()).isEqualTo(1);
        assertThat(result.results().getFirst().success()).isFalse();
        assertThat(result.results().getFirst().message()).contains("approved");
    }

    @Test
    void bulkApprove_marksNotFoundIdsAsFailed() {
        UUID unknownId = UUID.randomUUID();

        BulkApproveRequest request = new BulkApproveRequest(
                businessId, "owner@example.com", List.of(unknownId));

        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));
        when(pendingRepo.findByIdInAndBusinessId(List.of(unknownId), businessId))
                .thenReturn(List.of()); // nothing found

        BulkApproveResponse result = service.bulkApprove(request);

        assertThat(result.approved()).isEqualTo(0);
        assertThat(result.results()).hasSize(1);
        assertThat(result.results().getFirst().success()).isFalse();
        assertThat(result.results().getFirst().message()).contains("Not found");
    }

    @Test
    void bulkApprove_wrongOwner_throws() {
        BulkApproveRequest request = new BulkApproveRequest(
                businessId, "hacker@evil.com", List.of(registrationId));

        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));

        assertThatThrownBy(() -> service.bulkApprove(request))
                .isInstanceOf(BusinessOwnershipException.class);
    }

    // ─── bulkReject ───────────────────────────────────────────────────────────

    @Test
    void bulkReject_rejectsAllPending() {
        UUID reg2Id = UUID.randomUUID();
        PendingEmployeeRegistration pending2 = PendingEmployeeRegistration.builder()
                .id(reg2Id)
                .businessId(businessId)
                .registrationTokenId(tokenId)
                .employeeName("Jane Smith")
                .employeeEmail("jane@example.com")
                .status(RegistrationStatus.PENDING)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        BulkRejectRequest request = new BulkRejectRequest(
                businessId, "owner@example.com", List.of(registrationId, reg2Id));

        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));
        when(pendingRepo.findByIdInAndBusinessId(List.of(registrationId, reg2Id), businessId))
                .thenReturn(List.of(pendingRegistration, pending2));
        when(pendingRepo.save(any())).thenReturn(pendingRegistration);

        BulkRejectResponse result = service.bulkReject(request);

        assertThat(result.totalRequested()).isEqualTo(2);
        assertThat(result.rejected()).isEqualTo(2);
        assertThat(result.skipped()).isEqualTo(0);
        assertThat(result.results()).allMatch(BulkRejectItemResult::success);
        assertThat(pendingRegistration.getStatus()).isEqualTo(RegistrationStatus.REJECTED);
        assertThat(pending2.getStatus()).isEqualTo(RegistrationStatus.REJECTED);
        verify(emailNotificationService).notifyEmployeeRejected(
                eq("jane@example.com"), eq("Jane Smith"), eq("Acme Corp"));
    }

    @Test
    void bulkReject_skipsNonPendingRegistrations() {
        pendingRegistration.setStatus(RegistrationStatus.APPROVED);

        BulkRejectRequest request = new BulkRejectRequest(
                businessId, "owner@example.com", List.of(registrationId));

        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));
        when(pendingRepo.findByIdInAndBusinessId(List.of(registrationId), businessId))
                .thenReturn(List.of(pendingRegistration));

        BulkRejectResponse result = service.bulkReject(request);

        assertThat(result.rejected()).isEqualTo(0);
        assertThat(result.skipped()).isEqualTo(1);
        assertThat(result.results().getFirst().success()).isFalse();
        assertThat(result.results().getFirst().message()).contains("approved");
    }

    @Test
    void bulkReject_marksNotFoundIdsAsFailed() {
        UUID unknownId = UUID.randomUUID();

        BulkRejectRequest request = new BulkRejectRequest(
                businessId, "owner@example.com", List.of(unknownId));

        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));
        when(pendingRepo.findByIdInAndBusinessId(List.of(unknownId), businessId))
                .thenReturn(List.of());

        BulkRejectResponse result = service.bulkReject(request);

        assertThat(result.rejected()).isEqualTo(0);
        assertThat(result.results()).hasSize(1);
        assertThat(result.results().getFirst().success()).isFalse();
        assertThat(result.results().getFirst().message()).contains("Not found");
    }

    @Test
    void bulkReject_wrongOwner_throws() {
        BulkRejectRequest request = new BulkRejectRequest(
                businessId, "hacker@evil.com", List.of(registrationId));

        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));

        assertThatThrownBy(() -> service.bulkReject(request))
                .isInstanceOf(BusinessOwnershipException.class);
    }
}

