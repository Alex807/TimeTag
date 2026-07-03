package com.alexburada.TimeTag.appointment;

import com.alexburada.TimeTag.appointment.dto.AppointmentResponse;
import com.alexburada.TimeTag.appointment.dto.CreateAppointmentRequest;
import com.alexburada.TimeTag.appointment.dto.OwnerAppointmentResponse;
import com.alexburada.TimeTag.appointment.entity.Appointment;
import com.alexburada.TimeTag.appointment.enums.AppointmentStatus;
import com.alexburada.TimeTag.appointment.mapper.AppointmentMapper;
import com.alexburada.TimeTag.appointment.repository.AppointmentRepository;
import com.alexburada.TimeTag.appointment.service.AppointmentServiceImpl;
import com.alexburada.TimeTag.availability.dto.AvailableSlotsResponse;
import com.alexburada.TimeTag.availability.dto.EmployeeSlots;
import com.alexburada.TimeTag.availability.service.SlotService;
import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.business.enums.BusinessCategory;
import com.alexburada.TimeTag.business.repository.BusinessRepository;
import com.alexburada.TimeTag.exception.AppointmentAccessException;
import com.alexburada.TimeTag.exception.AppointmentNotCancellableException;
import com.alexburada.TimeTag.exception.AppointmentNotFoundException;
import com.alexburada.TimeTag.exception.AppointmentNotReschedulableException;
import com.alexburada.TimeTag.exception.BusinessOwnershipException;
import com.alexburada.TimeTag.exception.ClientScheduleConflictException;
import com.alexburada.TimeTag.exception.EmployeeNotFoundException;
import com.alexburada.TimeTag.exception.EmployeeNotQualifiedException;
import com.alexburada.TimeTag.exception.RescheduleTooLateException;
import com.alexburada.TimeTag.exception.ServiceNotFoundException;
import com.alexburada.TimeTag.exception.SlotUnavailableException;
import com.alexburada.TimeTag.offering.entity.Service;
import com.alexburada.TimeTag.offering.enums.ServiceCategory;
import com.alexburada.TimeTag.offering.repository.ServiceRepository;
import com.alexburada.TimeTag.registration.entity.Employee;
import com.alexburada.TimeTag.registration.notification.EmailNotificationService;
import com.alexburada.TimeTag.registration.repository.EmployeeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

    private static final ZoneId BUCHAREST = ZoneId.of("Europe/Bucharest");
    private static final String CLIENT_EMAIL = "client@example.com";
    private static final String CLIENT_NAME = "Client One";

    @Mock private ServiceRepository serviceRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private AppointmentRepository appointmentRepository;
    @Mock private SlotService slotService;
    @Mock private AppointmentMapper appointmentMapper;
    @Mock private BusinessRepository businessRepository;
    @Mock private EmailNotificationService emailNotificationService;

    private static final Instant NOW = Instant.parse("2026-06-20T08:00:00Z");
    /** Fixed clock so the reschedule cutoff ("at least 6h ahead") is deterministic. */
    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

    private AppointmentServiceImpl appointmentService;

    private static final String OWNER_EMAIL = "owner@example.com";

    private UUID serviceId;
    private UUID employeeId;
    private UUID businessId;
    private Service service;
    private Employee employee;
    private Business business;
    private Instant start;
    private CreateAppointmentRequest request;

    @BeforeEach
    void setUp() {
        serviceId = UUID.randomUUID();
        employeeId = UUID.randomUUID();
        businessId = UUID.randomUUID();

        service = Service.builder()
                .id(serviceId)
                .name("Haircut")
                .price(new BigDecimal("50.00"))
                .durationMinutes(30)
                .category(ServiceCategory.HAIR)
                .active(true)
                .build();

        employee = Employee.builder().id(employeeId).businessId(businessId).name("Ana Pop").build();

        business = Business.builder()
                .id(businessId)
                .ownerEmail(OWNER_EMAIL)
                .businessName("Acme Salon")
                .primaryEmail("contact@acme.com")
                .primaryPhoneNumber("0700000000")
                .businessCategory(BusinessCategory.BEAUTY)
                .build();
        service.setBusiness(business); // so booking-confirmed notification can read the business name

        start = LocalDate.of(2026, 6, 22).atTime(10, 0).atZone(BUCHAREST).toInstant();
        request = new CreateAppointmentRequest(serviceId, employeeId, start, "note");

        appointmentService = new AppointmentServiceImpl(
                serviceRepository, employeeRepository, appointmentRepository, slotService,
                appointmentMapper, businessRepository, emailNotificationService, clock);
    }

    private AvailableSlotsResponse slotsFor(List<Instant> slots) {
        return new AvailableSlotsResponse(
                LocalDate.of(2026, 6, 22), 30,
                List.of(new EmployeeSlots(employeeId, "Ana Pop", slots)));
    }

    @Test
    void createAppointment_succeeds() {
        Appointment entity = Appointment.builder().id(UUID.randomUUID()).build();
        AppointmentResponse expected = new AppointmentResponse(
                entity.getId(), UUID.randomUUID(), "Acme", serviceId, "Haircut", new BigDecimal("50.00"),
                employeeId, "Ana Pop", start, start.plusSeconds(1800), AppointmentStatus.CONFIRMED, "note", Instant.now(), false);

        when(serviceRepository.findByIdAndActiveTrue(serviceId)).thenReturn(Optional.of(service));
        when(employeeRepository.findByIdAndActiveTrue(employeeId)).thenReturn(Optional.of(employee));
        when(slotService.getAvailableSlots(eq(serviceId), eq(employeeId), any(LocalDate.class), isNull(), eq(15), isNull()))
                .thenReturn(slotsFor(List.of(start)));
        when(appointmentRepository.countClientOverlapping(
                eq(CLIENT_EMAIL), eq(AppointmentStatus.CONFIRMED), any(), any())).thenReturn(0L);
        when(appointmentMapper.toEntity(eq(service), eq(employee), eq(CLIENT_EMAIL), eq(CLIENT_NAME), any(), any(), any()))
                .thenReturn(entity);
        when(appointmentRepository.save(entity)).thenReturn(entity);
        when(appointmentMapper.toResponse(entity)).thenReturn(expected);

        AppointmentResponse result = appointmentService.createAppointment(request, CLIENT_EMAIL, CLIENT_NAME);

        assertThat(result).isEqualTo(expected);
        assertThat(result.status()).isEqualTo(AppointmentStatus.CONFIRMED);
        verify(appointmentRepository).save(entity);
    }

    @Test
    void createAppointment_serviceNotFound_throws() {
        when(serviceRepository.findByIdAndActiveTrue(serviceId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> appointmentService.createAppointment(request, CLIENT_EMAIL, CLIENT_NAME))
                .isInstanceOf(ServiceNotFoundException.class);
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void createAppointment_employeeNotFound_throws() {
        when(serviceRepository.findByIdAndActiveTrue(serviceId)).thenReturn(Optional.of(service));
        when(employeeRepository.findByIdAndActiveTrue(employeeId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> appointmentService.createAppointment(request, CLIENT_EMAIL, CLIENT_NAME))
                .isInstanceOf(EmployeeNotFoundException.class);
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void createAppointment_employeeNotQualified_propagates() {
        when(serviceRepository.findByIdAndActiveTrue(serviceId)).thenReturn(Optional.of(service));
        when(employeeRepository.findByIdAndActiveTrue(employeeId)).thenReturn(Optional.of(employee));
        when(slotService.getAvailableSlots(eq(serviceId), eq(employeeId), any(LocalDate.class), isNull(), eq(15), isNull()))
                .thenThrow(new EmployeeNotQualifiedException("not qualified"));

        assertThatThrownBy(() -> appointmentService.createAppointment(request, CLIENT_EMAIL, CLIENT_NAME))
                .isInstanceOf(EmployeeNotQualifiedException.class);
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void createAppointment_slotNotFree_throwsSlotUnavailable() {
        when(serviceRepository.findByIdAndActiveTrue(serviceId)).thenReturn(Optional.of(service));
        when(employeeRepository.findByIdAndActiveTrue(employeeId)).thenReturn(Optional.of(employee));
        // The requested start is not among the employee's free slots.
        when(slotService.getAvailableSlots(eq(serviceId), eq(employeeId), any(LocalDate.class), isNull(), eq(15), isNull()))
                .thenReturn(slotsFor(List.of()));

        assertThatThrownBy(() -> appointmentService.createAppointment(request, CLIENT_EMAIL, CLIENT_NAME))
                .isInstanceOf(SlotUnavailableException.class);
        verify(appointmentRepository, never()).countClientOverlapping(any(), any(), any(), any());
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void createAppointment_clientHasOverlappingAppointment_throwsConflict() {
        when(serviceRepository.findByIdAndActiveTrue(serviceId)).thenReturn(Optional.of(service));
        when(employeeRepository.findByIdAndActiveTrue(employeeId)).thenReturn(Optional.of(employee));
        when(slotService.getAvailableSlots(eq(serviceId), eq(employeeId), any(LocalDate.class), isNull(), eq(15), isNull()))
                .thenReturn(slotsFor(List.of(start)));
        // Client already booked elsewhere at this time.
        when(appointmentRepository.countClientOverlapping(
                eq(CLIENT_EMAIL), eq(AppointmentStatus.CONFIRMED), any(), any())).thenReturn(1L);

        assertThatThrownBy(() -> appointmentService.createAppointment(request, CLIENT_EMAIL, CLIENT_NAME))
                .isInstanceOf(ClientScheduleConflictException.class);
        verify(appointmentRepository, never()).save(any());
    }

    // ── My appointments + cancel ──────────────────────────────────────────────

    @Test
    void getMyAppointments_returnsMappedList() {
        Appointment appt = Appointment.builder()
                .id(UUID.randomUUID()).clientEmail(CLIENT_EMAIL).status(AppointmentStatus.CONFIRMED)
                .startTime(start).endTime(start.plusSeconds(1800)).build();
        AppointmentResponse resp = new AppointmentResponse(
                appt.getId(), UUID.randomUUID(), "Acme", serviceId, "Haircut", new BigDecimal("50.00"),
                employeeId, "Ana Pop", start, start.plusSeconds(1800), AppointmentStatus.CONFIRMED, null, Instant.now(), false);

        when(appointmentRepository.findByClientEmailIgnoreCaseOrderByStartTimeDesc(CLIENT_EMAIL))
                .thenReturn(List.of(appt));
        when(appointmentMapper.toResponse(appt)).thenReturn(resp);

        List<AppointmentResponse> result = appointmentService.getMyAppointments(CLIENT_EMAIL);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).serviceName()).isEqualTo("Haircut");
    }

    @Test
    void getMyAppointment_succeeds() {
        UUID apptId = UUID.randomUUID();
        Appointment appt = Appointment.builder()
                .id(apptId).clientEmail(CLIENT_EMAIL).status(AppointmentStatus.CONFIRMED)
                .business(business).service(service).employee(employee)
                .startTime(start).endTime(start.plusSeconds(1800)).build();
        AppointmentResponse resp = new AppointmentResponse(
                apptId, businessId, "Acme Salon", serviceId, "Haircut", new BigDecimal("50.00"),
                employeeId, "Ana Pop", start, start.plusSeconds(1800), AppointmentStatus.CONFIRMED, null, null, false);
        when(appointmentRepository.findById(apptId)).thenReturn(Optional.of(appt));
        when(appointmentMapper.toResponse(appt)).thenReturn(resp);

        AppointmentResponse result = appointmentService.getMyAppointment(apptId, CLIENT_EMAIL);

        assertThat(result).isEqualTo(resp);
    }

    @Test
    void getMyAppointment_notOwner_throwsAccess() {
        UUID apptId = UUID.randomUUID();
        Appointment appt = Appointment.builder()
                .id(apptId).clientEmail("someone.else@example.com").status(AppointmentStatus.CONFIRMED).build();
        when(appointmentRepository.findById(apptId)).thenReturn(Optional.of(appt));

        assertThatThrownBy(() -> appointmentService.getMyAppointment(apptId, CLIENT_EMAIL))
                .isInstanceOf(AppointmentAccessException.class);
    }

    @Test
    void getMyAppointment_notFound_throws() {
        UUID apptId = UUID.randomUUID();
        when(appointmentRepository.findById(apptId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> appointmentService.getMyAppointment(apptId, CLIENT_EMAIL))
                .isInstanceOf(AppointmentNotFoundException.class);
    }

    @Test
    void cancelAppointment_succeeds() {
        UUID apptId = UUID.randomUUID();
        Appointment appt = Appointment.builder()
                .id(apptId).clientEmail(CLIENT_EMAIL).status(AppointmentStatus.CONFIRMED)
                .business(business).service(service).employee(employee).startTime(start).build();
        when(appointmentRepository.findById(apptId)).thenReturn(Optional.of(appt));
        when(appointmentRepository.save(appt)).thenReturn(appt);

        appointmentService.cancelAppointment(apptId, CLIENT_EMAIL);

        assertThat(appt.getStatus()).isEqualTo(AppointmentStatus.CANCELLED);
        verify(appointmentRepository).save(appt);
    }

    @Test
    void cancelAppointment_notFound_throws() {
        UUID apptId = UUID.randomUUID();
        when(appointmentRepository.findById(apptId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> appointmentService.cancelAppointment(apptId, CLIENT_EMAIL))
                .isInstanceOf(AppointmentNotFoundException.class);
    }

    @Test
    void cancelAppointment_notOwner_throws() {
        UUID apptId = UUID.randomUUID();
        Appointment appt = Appointment.builder()
                .id(apptId).clientEmail("someone.else@example.com").status(AppointmentStatus.CONFIRMED).build();
        when(appointmentRepository.findById(apptId)).thenReturn(Optional.of(appt));

        assertThatThrownBy(() -> appointmentService.cancelAppointment(apptId, CLIENT_EMAIL))
                .isInstanceOf(AppointmentAccessException.class);
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void cancelAppointment_notConfirmed_throws() {
        UUID apptId = UUID.randomUUID();
        Appointment appt = Appointment.builder()
                .id(apptId).clientEmail(CLIENT_EMAIL).status(AppointmentStatus.CANCELLED).build();
        when(appointmentRepository.findById(apptId)).thenReturn(Optional.of(appt));

        assertThatThrownBy(() -> appointmentService.cancelAppointment(apptId, CLIENT_EMAIL))
                .isInstanceOf(AppointmentNotCancellableException.class);
        verify(appointmentRepository, never()).save(any());
    }

    // ── Owner calendar ────────────────────────────────────────────────────────

    @Test
    void getEmployeeCalendar_succeeds() {
        LocalDate weekStart = LocalDate.of(2026, 6, 15);
        Appointment appt = Appointment.builder()
                .id(UUID.randomUUID()).employee(employee).clientName("Bob").clientEmail("bob@example.com")
                .status(AppointmentStatus.CONFIRMED).startTime(start).endTime(start.plusSeconds(1800)).build();
        OwnerAppointmentResponse resp = new OwnerAppointmentResponse(
                appt.getId(), employeeId, serviceId, "Bob", "bob@example.com", "Haircut",
                start, start.plusSeconds(1800), AppointmentStatus.CONFIRMED, null, null);

        when(employeeRepository.findById(employeeId)).thenReturn(Optional.of(employee));
        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));
        when(appointmentRepository.findCalendarAppointments(
                eq(employeeId), eq(AppointmentStatus.CONFIRMED), any(), any())).thenReturn(List.of(appt));
        when(appointmentMapper.toOwnerResponse(appt)).thenReturn(resp);

        List<OwnerAppointmentResponse> result =
                appointmentService.getEmployeeCalendar(employeeId, OWNER_EMAIL, weekStart);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).clientName()).isEqualTo("Bob");
    }

    @Test
    void getEmployeeCalendar_wrongOwner_throws() {
        when(employeeRepository.findById(employeeId)).thenReturn(Optional.of(employee));
        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));

        assertThatThrownBy(() ->
                appointmentService.getEmployeeCalendar(employeeId, "hacker@evil.com", LocalDate.of(2026, 6, 15)))
                .isInstanceOf(BusinessOwnershipException.class);
    }

    @Test
    void getEmployeeCalendar_employeeNotFound_throws() {
        when(employeeRepository.findById(employeeId)).thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                appointmentService.getEmployeeCalendar(employeeId, OWNER_EMAIL, LocalDate.of(2026, 6, 15)))
                .isInstanceOf(EmployeeNotFoundException.class);
    }

    // ── Reschedule (in-place, time only) ────────────────────────────────────────

    private static final java.time.Instant NEW_START =
            LocalDate.of(2026, 6, 22).atTime(14, 0).atZone(BUCHAREST).toInstant();

    @Test
    void rescheduleAppointment_succeeds() {
        UUID apptId = UUID.randomUUID();
        Instant newEnd = NEW_START.plusSeconds(1800);
        Appointment appt = Appointment.builder()
                .id(apptId).clientEmail(CLIENT_EMAIL).clientName(CLIENT_NAME).status(AppointmentStatus.CONFIRMED)
                .business(business).service(service).employee(employee)
                .startTime(start).endTime(start.plusSeconds(1800)).reminderSentAt(start).build();
        AppointmentResponse expected = new AppointmentResponse(
                apptId, businessId, "Acme Salon", serviceId, "Haircut", new BigDecimal("50.00"),
                employeeId, "Ana Pop", NEW_START, newEnd, AppointmentStatus.CONFIRMED, null, null, false);

        when(appointmentRepository.findById(apptId)).thenReturn(Optional.of(appt));
        when(slotService.getAvailableSlots(eq(serviceId), eq(employeeId), any(LocalDate.class), isNull(), eq(15), eq(apptId)))
                .thenReturn(slotsFor(List.of(NEW_START)));
        when(appointmentRepository.countClientOverlappingExcluding(
                eq(CLIENT_EMAIL), eq(AppointmentStatus.CONFIRMED), eq(NEW_START), eq(newEnd), eq(apptId))).thenReturn(0L);
        when(appointmentRepository.save(appt)).thenReturn(appt);
        when(appointmentMapper.toResponse(appt)).thenReturn(expected);

        AppointmentResponse result = appointmentService.rescheduleAppointment(apptId, NEW_START, CLIENT_EMAIL);

        assertThat(result).isEqualTo(expected);
        assertThat(appt.getStartTime()).isEqualTo(NEW_START);
        assertThat(appt.getEndTime()).isEqualTo(newEnd);
        assertThat(appt.getReminderSentAt()).isNull(); // cleared so the auto-sweep re-sends for the new time
        verify(appointmentRepository).save(appt);
    }

    @Test
    void rescheduleAppointment_notOwner_throwsAccess() {
        UUID apptId = UUID.randomUUID();
        Appointment appt = Appointment.builder()
                .id(apptId).clientEmail("someone.else@example.com").status(AppointmentStatus.CONFIRMED).build();
        when(appointmentRepository.findById(apptId)).thenReturn(Optional.of(appt));

        assertThatThrownBy(() -> appointmentService.rescheduleAppointment(apptId, NEW_START, CLIENT_EMAIL))
                .isInstanceOf(AppointmentAccessException.class);
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void rescheduleAppointment_notConfirmed_throwsNotReschedulable() {
        UUID apptId = UUID.randomUUID();
        Appointment appt = Appointment.builder()
                .id(apptId).clientEmail(CLIENT_EMAIL).status(AppointmentStatus.CANCELLED)
                .business(business).service(service).employee(employee).build();
        when(appointmentRepository.findById(apptId)).thenReturn(Optional.of(appt));

        assertThatThrownBy(() -> appointmentService.rescheduleAppointment(apptId, NEW_START, CLIENT_EMAIL))
                .isInstanceOf(AppointmentNotReschedulableException.class);
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void rescheduleAppointment_newSlotTaken_throwsSlotUnavailable() {
        UUID apptId = UUID.randomUUID();
        Appointment appt = Appointment.builder()
                .id(apptId).clientEmail(CLIENT_EMAIL).status(AppointmentStatus.CONFIRMED)
                .business(business).service(service).employee(employee)
                .startTime(start).endTime(start.plusSeconds(1800)).build();
        when(appointmentRepository.findById(apptId)).thenReturn(Optional.of(appt));
        // The requested new time is not among the employee's free slots.
        when(slotService.getAvailableSlots(eq(serviceId), eq(employeeId), any(LocalDate.class), isNull(), eq(15), eq(apptId)))
                .thenReturn(slotsFor(List.of()));

        assertThatThrownBy(() -> appointmentService.rescheduleAppointment(apptId, NEW_START, CLIENT_EMAIL))
                .isInstanceOf(SlotUnavailableException.class);
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void rescheduleAppointmentAsOwner_succeeds() {
        UUID apptId = UUID.randomUUID();
        Instant newEnd = NEW_START.plusSeconds(1800);
        Appointment appt = Appointment.builder()
                .id(apptId).clientEmail(CLIENT_EMAIL).clientName(CLIENT_NAME).status(AppointmentStatus.CONFIRMED)
                .business(business).service(service).employee(employee)
                .startTime(start).endTime(start.plusSeconds(1800)).build();
        AppointmentResponse expected = new AppointmentResponse(
                apptId, businessId, "Acme Salon", serviceId, "Haircut", new BigDecimal("50.00"),
                employeeId, "Ana Pop", NEW_START, newEnd, AppointmentStatus.CONFIRMED, null, null, false);
        when(appointmentRepository.findById(apptId)).thenReturn(Optional.of(appt));
        when(slotService.getAvailableSlots(eq(serviceId), eq(employeeId), any(LocalDate.class), isNull(), eq(15), eq(apptId)))
                .thenReturn(slotsFor(List.of(NEW_START)));
        when(appointmentRepository.countClientOverlappingExcluding(
                eq(CLIENT_EMAIL), eq(AppointmentStatus.CONFIRMED), eq(NEW_START), eq(newEnd), eq(apptId))).thenReturn(0L);
        when(appointmentRepository.save(appt)).thenReturn(appt);
        when(appointmentMapper.toResponse(appt)).thenReturn(expected);

        AppointmentResponse result = appointmentService.rescheduleAppointmentAsOwner(apptId, NEW_START, OWNER_EMAIL);

        assertThat(result).isEqualTo(expected);
        assertThat(appt.getStartTime()).isEqualTo(NEW_START);
        verify(appointmentRepository).save(appt);
    }

    @Test
    void rescheduleAppointmentAsOwner_wrongOwner_throwsOwnership() {
        UUID apptId = UUID.randomUUID();
        Appointment appt = Appointment.builder()
                .id(apptId).clientEmail(CLIENT_EMAIL).status(AppointmentStatus.CONFIRMED)
                .business(business).service(service).employee(employee).build();
        when(appointmentRepository.findById(apptId)).thenReturn(Optional.of(appt));

        assertThatThrownBy(() -> appointmentService.rescheduleAppointmentAsOwner(apptId, NEW_START, "hacker@evil.com"))
                .isInstanceOf(BusinessOwnershipException.class);
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void rescheduleAppointment_within6hOfStart_throwsTooLate() {
        UUID apptId = UUID.randomUUID();
        Instant soon = NOW.plus(Duration.ofHours(3)); // starts within the 6h client cutoff
        Appointment appt = Appointment.builder()
                .id(apptId).clientEmail(CLIENT_EMAIL).status(AppointmentStatus.CONFIRMED)
                .business(business).service(service).employee(employee)
                .startTime(soon).endTime(soon.plusSeconds(1800)).build();
        when(appointmentRepository.findById(apptId)).thenReturn(Optional.of(appt));

        assertThatThrownBy(() -> appointmentService.rescheduleAppointment(apptId, NEW_START, CLIENT_EMAIL))
                .isInstanceOf(RescheduleTooLateException.class);
        verify(appointmentRepository, never()).save(any());
        verifyNoInteractions(slotService); // blocked before any slot validation
    }

    @Test
    void rescheduleAppointmentAsOwner_within6h_isNotRestricted() {
        UUID apptId = UUID.randomUUID();
        Instant soon = NOW.plus(Duration.ofHours(3)); // within 6h, but the owner override ignores the cutoff
        Instant newEnd = NEW_START.plusSeconds(1800);
        Appointment appt = Appointment.builder()
                .id(apptId).clientEmail(CLIENT_EMAIL).clientName(CLIENT_NAME).status(AppointmentStatus.CONFIRMED)
                .business(business).service(service).employee(employee)
                .startTime(soon).endTime(soon.plusSeconds(1800)).build();
        AppointmentResponse expected = new AppointmentResponse(
                apptId, businessId, "Acme Salon", serviceId, "Haircut", new BigDecimal("50.00"),
                employeeId, "Ana Pop", NEW_START, newEnd, AppointmentStatus.CONFIRMED, null, null, false);
        when(appointmentRepository.findById(apptId)).thenReturn(Optional.of(appt));
        when(slotService.getAvailableSlots(eq(serviceId), eq(employeeId), any(LocalDate.class), isNull(), eq(15), eq(apptId)))
                .thenReturn(slotsFor(List.of(NEW_START)));
        when(appointmentRepository.countClientOverlappingExcluding(
                eq(CLIENT_EMAIL), eq(AppointmentStatus.CONFIRMED), eq(NEW_START), eq(newEnd), eq(apptId))).thenReturn(0L);
        when(appointmentRepository.save(appt)).thenReturn(appt);
        when(appointmentMapper.toResponse(appt)).thenReturn(expected);

        AppointmentResponse result = appointmentService.rescheduleAppointmentAsOwner(apptId, NEW_START, OWNER_EMAIL);

        assertThat(result).isEqualTo(expected);
        verify(appointmentRepository).save(appt);
    }
}
