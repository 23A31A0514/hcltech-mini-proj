package com.queueless.service;

import com.queueless.dto.AppointmentRequest;
import com.queueless.dto.AppointmentResponse;
import com.queueless.entity.Appointment;
import com.queueless.entity.AppointmentStatus;
import com.queueless.entity.CollegeService;
import com.queueless.entity.RoleName;
import com.queueless.entity.TokenCounter;
import com.queueless.entity.User;
import com.queueless.exception.BusinessException;
import com.queueless.exception.DuplicateResourceException;
import com.queueless.exception.ResourceNotFoundException;
import com.queueless.repository.AppointmentRepository;
import com.queueless.repository.TokenCounterRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
public class AppointmentService {

    private static final List<AppointmentStatus> ACTIVE_STATUSES =
            List.of(AppointmentStatus.WAITING, AppointmentStatus.SERVING);

    private final AppointmentRepository appointmentRepository;
    private final TokenCounterRepository tokenCounterRepository;
    private final ServiceManagementService serviceManagementService;

    public AppointmentService(AppointmentRepository appointmentRepository,
                              TokenCounterRepository tokenCounterRepository,
                              ServiceManagementService serviceManagementService) {
        this.appointmentRepository = appointmentRepository;
        this.tokenCounterRepository = tokenCounterRepository;
        this.serviceManagementService = serviceManagementService;
    }

    @Transactional
    public AppointmentResponse bookAppointment(User student, AppointmentRequest req) {
        CollegeService service = serviceManagementService.findEntityById(req.getServiceId());
        if (!service.isActive()) {
            throw new BusinessException("This service is currently unavailable for bookings.");
        }

        LocalDate bookingDate = req.getBookingDate() != null ? req.getBookingDate() : LocalDate.now();
        if (bookingDate.isBefore(LocalDate.now())) {
            throw new BusinessException("Cannot book an appointment for a past date.");
        }
        if (bookingDate.isAfter(LocalDate.now().plusDays(14))) {
            throw new BusinessException("Appointments can be booked up to 14 days in advance.");
        }

        // Prevent multiple active bookings by the same student for the same service and date
        boolean alreadyActive = appointmentRepository.existsByUserIdAndServiceIdAndBookingDateAndStatusIn(
                student.getId(), service.getId(), bookingDate, ACTIVE_STATUSES);
        if (alreadyActive) {
            throw new DuplicateResourceException(
                    "You already have an active token for " + service.getName() + " on " + bookingDate + "."
            );
        }

        // Acquire pessimistic write lock on the per-service/date token counter row
        TokenCounter counter = getOrCreateCounterForUpdate(service, bookingDate);

        // Check daily capacity inside the transaction lock (excluding cancelled bookings)
        long activeOrCompletedToday = appointmentRepository.countByServiceIdAndBookingDateAndStatusNot(
                service.getId(), bookingDate, AppointmentStatus.CANCELLED);
        if (activeOrCompletedToday >= service.getDailyCapacity()) {
            throw new BusinessException(
                    service.getName() + " has reached its maximum daily capacity (" +
                    service.getDailyCapacity() + ") for " + bookingDate + "."
            );
        }

        int nextSequence = counter.getLastSequence() + 1;
        counter.setLastSequence(nextSequence);
        tokenCounterRepository.save(counter);

        String tokenNumber = formatToken(service.getCode(), nextSequence);

        Appointment appointment = new Appointment();
        appointment.setUser(student);
        appointment.setService(service);
        appointment.setBookingDate(bookingDate);
        appointment.setBookingTime(LocalTime.now().withNano(0));
        appointment.setTokenSequence(nextSequence);
        appointment.setTokenNumber(tokenNumber);
        appointment.setStatus(AppointmentStatus.WAITING);
        if (req.getNotes() != null && !req.getNotes().isBlank()) {
            appointment.setNotes(req.getNotes().trim());
        }

        Appointment saved = appointmentRepository.save(appointment);
        long peopleAhead = appointmentRepository.countPeopleAhead(
                service.getId(), bookingDate, saved.getTokenSequence());
        return DtoMapper.toAppointmentResponse(saved, peopleAhead);
    }

    private TokenCounter getOrCreateCounterForUpdate(CollegeService service, LocalDate date) {
        return tokenCounterRepository.findByServiceIdAndCounterDateForUpdate(service.getId(), date)
                .orElseGet(() -> {
                    try {
                        TokenCounter created = new TokenCounter(service, date, 0);
                        return tokenCounterRepository.saveAndFlush(created);
                    } catch (DataIntegrityViolationException ex) {
                        // Another concurrent transaction just inserted the row; lock it now
                        return tokenCounterRepository.findByServiceIdAndCounterDateForUpdate(service.getId(), date)
                                .orElseThrow(() -> new BusinessException("Could not allocate token counter. Please retry."));
                    }
                });
    }

    public String formatToken(String serviceCode, int sequence) {
        return String.format("%s-%03d", serviceCode.toUpperCase(), sequence);
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> getMyAppointments(User student) {
        return appointmentRepository.findByUserIdOrderByBookingDateDescTokenSequenceDesc(student.getId())
                .stream()
                .map(this::toResponseWithQueue)
                .toList();
    }

    @Transactional(readOnly = true)
    public AppointmentResponse getAppointmentById(Long id, User currentUser) {
        Appointment appointment = findById(id);
        boolean isAdmin = currentUser.hasRole(RoleName.ROLE_ADMIN);
        if (!isAdmin && !appointment.getUser().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException("You do not have permission to view this appointment.");
        }
        return toResponseWithQueue(appointment);
    }

    @Transactional
    public AppointmentResponse cancelByStudent(Long id, User student) {
        Appointment appointment = findById(id);
        if (!appointment.getUser().getId().equals(student.getId())) {
            throw new AccessDeniedException("You can only cancel your own appointments.");
        }
        if (appointment.getStatus() != AppointmentStatus.WAITING) {
            throw new BusinessException("Only WAITING appointments can be cancelled by students.");
        }
        appointment.setStatus(AppointmentStatus.CANCELLED);
        appointment.setCancelledAt(LocalDateTime.now());
        Appointment saved = appointmentRepository.save(appointment);
        return DtoMapper.toAppointmentResponse(saved, 0);
    }

    @Transactional
    public AppointmentResponse cancelByAdmin(Long id) {
        Appointment appointment = findById(id);
        if (appointment.getStatus() == AppointmentStatus.COMPLETED) {
            throw new BusinessException("Completed appointments cannot be cancelled.");
        }
        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            throw new BusinessException("This appointment is already cancelled.");
        }
        appointment.setStatus(AppointmentStatus.CANCELLED);
        appointment.setCancelledAt(LocalDateTime.now());
        Appointment saved = appointmentRepository.save(appointment);
        return DtoMapper.toAppointmentResponse(saved, 0);
    }

    @Transactional
    public AppointmentResponse completeAppointment(Long id) {
        Appointment appointment = findById(id);
        if (appointment.getStatus() != AppointmentStatus.SERVING) {
            throw new BusinessException("Only a currently SERVING appointment can be marked as completed.");
        }
        appointment.setStatus(AppointmentStatus.COMPLETED);
        appointment.setCompletedAt(LocalDateTime.now());
        Appointment saved = appointmentRepository.save(appointment);
        return DtoMapper.toAppointmentResponse(saved, 0);
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> searchAppointmentsForAdmin(Long serviceId,
                                                                LocalDate date,
                                                                AppointmentStatus status,
                                                                String search) {
        return appointmentRepository.searchAppointments(
                        serviceId,
                        date,
                        status,
                        search == null ? "" : search.trim())
                .stream()
                .map(this::toResponseWithQueue)
                .toList();
    }

    @Transactional(readOnly = true)
    public Appointment findById(Long id) {
        return appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found with ID: " + id));
    }

    private AppointmentResponse toResponseWithQueue(Appointment a) {
        long peopleAhead = 0;
        if (a.getStatus() == AppointmentStatus.WAITING) {
            peopleAhead = appointmentRepository.countPeopleAhead(
                    a.getService().getId(), a.getBookingDate(), a.getTokenSequence());
        }
        return DtoMapper.toAppointmentResponse(a, peopleAhead);
    }
}
