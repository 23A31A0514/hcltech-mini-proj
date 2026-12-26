package com.queueless.service;

import com.queueless.dto.AppointmentResponse;
import com.queueless.dto.QueueResponse;
import com.queueless.entity.Appointment;
import com.queueless.entity.AppointmentStatus;
import com.queueless.entity.CollegeService;
import com.queueless.entity.RoleName;
import com.queueless.entity.User;
import com.queueless.exception.BusinessException;
import com.queueless.repository.AppointmentRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class QueueService {

    private final AppointmentRepository appointmentRepository;
    private final ServiceManagementService serviceManagementService;
    private final AppointmentService appointmentService;

    public QueueService(AppointmentRepository appointmentRepository,
                        ServiceManagementService serviceManagementService,
                        AppointmentService appointmentService) {
        this.appointmentRepository = appointmentRepository;
        this.serviceManagementService = serviceManagementService;
        this.appointmentService = appointmentService;
    }

    @Transactional(readOnly = true)
    public QueueResponse getServiceQueue(Long serviceId, LocalDate date) {
        CollegeService service = serviceManagementService.findEntityById(serviceId);
        LocalDate targetDate = date != null ? date : LocalDate.now();
        return buildQueueResponse(service, targetDate, null);
    }

    @Transactional(readOnly = true)
    public QueueResponse getMyQueuePosition(Long appointmentId, User currentUser) {
        Appointment appointment = appointmentService.findById(appointmentId);
        boolean isAdmin = currentUser.hasRole(RoleName.ROLE_ADMIN);
        if (!isAdmin && !appointment.getUser().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException("You do not have permission to track this token.");
        }
        return buildQueueResponse(appointment.getService(), appointment.getBookingDate(), appointment);
    }

    @Transactional
    public AppointmentResponse callNextToken(Long serviceId, LocalDate date) {
        CollegeService service = serviceManagementService.findEntityById(serviceId);
        LocalDate targetDate = date != null ? date : LocalDate.now();

        // Ensure no multiple simultaneous SERVING appointments for the same service and date
        Optional<Appointment> currentlyServing = appointmentRepository
                .findFirstByServiceIdAndBookingDateAndStatusOrderByTokenSequenceAsc(
                        service.getId(), targetDate, AppointmentStatus.SERVING);
        if (currentlyServing.isPresent()) {
            throw new BusinessException(
                    "Token " + currentlyServing.get().getTokenNumber() +
                    " is currently being served. Please complete or cancel it before calling the next token."
            );
        }

        Appointment nextWaiting = appointmentRepository
                .findFirstByServiceIdAndBookingDateAndStatusOrderByTokenSequenceAsc(
                        service.getId(), targetDate, AppointmentStatus.WAITING)
                .orElseThrow(() -> new BusinessException(
                        "No waiting tokens in the queue for " + service.getName() + " on " + targetDate + "."
                ));

        nextWaiting.setStatus(AppointmentStatus.SERVING);
        nextWaiting.setServingAt(LocalDateTime.now());
        Appointment saved = appointmentRepository.save(nextWaiting);
        return DtoMapper.toAppointmentResponse(saved, 0);
    }

    private QueueResponse buildQueueResponse(CollegeService service, LocalDate date, Appointment myAppointment) {
        List<Appointment> allForDay = appointmentRepository
                .findByServiceIdAndBookingDateOrderByTokenSequenceAsc(service.getId(), date);

        Appointment serving = null;
        List<Appointment> waiting = new ArrayList<>();
        long completedCount = 0;
        long cancelledCount = 0;

        for (Appointment a : allForDay) {
            switch (a.getStatus()) {
                case SERVING -> {
                    if (serving == null) {
                        serving = a;
                    }
                }
                case WAITING -> waiting.add(a);
                case COMPLETED -> completedCount++;
                case CANCELLED -> cancelledCount++;
            }
        }

        List<QueueResponse.QueueEntry> waitingEntries = new ArrayList<>();
        for (int i = 0; i < waiting.size(); i++) {
            Appointment w = waiting.get(i);
            QueueResponse.QueueEntry entry = new QueueResponse.QueueEntry();
            entry.setAppointmentId(w.getId());
            entry.setTokenNumber(w.getTokenNumber());
            entry.setStudentName(w.getUser().getFullName());
            entry.setStudentId(w.getUser().getStudentId());
            entry.setStatus(w.getStatus());
            entry.setBookingTime(w.getBookingTime() != null ? w.getBookingTime().toString() : "");
            entry.setPosition(i + 1);
            waitingEntries.add(entry);
        }

        QueueResponse res = new QueueResponse();
        res.setServiceId(service.getId());
        res.setServiceCode(service.getCode());
        res.setServiceName(service.getName());
        res.setServiceIcon(service.getIcon());
        res.setDate(date);
        res.setAverageProcessingMinutes(service.getAverageProcessingMinutes());
        res.setActiveQueue(serving != null || !waiting.isEmpty());
        res.setWaitingCount(waiting.size());
        res.setCompletedCount(completedCount);
        res.setCancelledCount(cancelledCount);
        res.setWaitingList(waitingEntries);

        if (serving != null) {
            res.setCurrentlyServingToken(serving.getTokenNumber());
            res.setCurrentlyServingAppointmentId(serving.getId());
            res.setCurrentlyServingStudentName(serving.getUser().getFullName());
        }
        if (!waiting.isEmpty()) {
            res.setNextToken(waiting.get(0).getTokenNumber());
        }

        if (myAppointment != null) {
            res.setMyAppointmentId(myAppointment.getId());
            res.setMyTokenNumber(myAppointment.getTokenNumber());
            res.setMyStatus(myAppointment.getStatus());

            if (myAppointment.getStatus() == AppointmentStatus.WAITING) {
                long peopleAhead = appointmentRepository.countPeopleAhead(
                        service.getId(), date, myAppointment.getTokenSequence());
                res.setPeopleAhead(peopleAhead);
                res.setEstimatedWaitMinutes(peopleAhead * service.getAverageProcessingMinutes());

                long eligibleTotal = completedCount + (serving != null ? 1 : 0) + peopleAhead + 1;
                long doneBefore = completedCount + (serving != null ? 1 : 0);
                int pct = eligibleTotal > 0 ? (int) Math.min(95, Math.round((doneBefore * 100.0) / eligibleTotal)) : 0;
                res.setProgressPercent(Math.max(5, pct));
                res.setQueueMessage(peopleAhead == 0
                        ? "You are next in line! Please stay close to the counter."
                        : peopleAhead + " student(s) ahead of you.");
            } else if (myAppointment.getStatus() == AppointmentStatus.SERVING) {
                res.setPeopleAhead(0);
                res.setEstimatedWaitMinutes(0);
                res.setProgressPercent(100);
                res.setQueueMessage("It is your turn now! Please proceed to the counter.");
            } else if (myAppointment.getStatus() == AppointmentStatus.COMPLETED) {
                res.setPeopleAhead(0);
                res.setEstimatedWaitMinutes(0);
                res.setProgressPercent(100);
                res.setQueueMessage("Your appointment has been completed.");
            } else {
                res.setPeopleAhead(0);
                res.setEstimatedWaitMinutes(0);
                res.setProgressPercent(0);
                res.setQueueMessage("This appointment was cancelled.");
            }
        } else {
            res.setPeopleAhead(waiting.size());
            res.setEstimatedWaitMinutes(waiting.size() * (long) service.getAverageProcessingMinutes());
            long totalEligible = completedCount + waiting.size() + (serving != null ? 1 : 0);
            res.setProgressPercent(totalEligible > 0 ? (int) Math.round((completedCount * 100.0) / totalEligible) : 0);
            res.setQueueMessage(res.isActiveQueue()
                    ? waiting.size() + " waiting in queue."
                    : "No active queue for this service on " + date + ".");
        }

        return res;
    }
}
