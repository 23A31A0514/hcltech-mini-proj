package com.queueless.service;

import com.queueless.dto.AnalyticsResponse;
import com.queueless.dto.AppointmentResponse;
import com.queueless.dto.DashboardResponse;
import com.queueless.dto.ServiceResponse;
import com.queueless.entity.Appointment;
import com.queueless.entity.AppointmentStatus;
import com.queueless.entity.RoleName;
import com.queueless.repository.AppointmentRepository;
import com.queueless.repository.ServiceRepository;
import com.queueless.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AnalyticsService {

    private final UserRepository userRepository;
    private final AppointmentRepository appointmentRepository;
    private final ServiceRepository serviceRepository;
    private final ServiceManagementService serviceManagementService;

    public AnalyticsService(UserRepository userRepository,
                            AppointmentRepository appointmentRepository,
                            ServiceRepository serviceRepository,
                            ServiceManagementService serviceManagementService) {
        this.userRepository = userRepository;
        this.appointmentRepository = appointmentRepository;
        this.serviceRepository = serviceRepository;
        this.serviceManagementService = serviceManagementService;
    }

    @Transactional(readOnly = true)
    public DashboardResponse getAdminDashboard() {
        LocalDate today = LocalDate.now();
        DashboardResponse res = new DashboardResponse();

        res.setTotalStudents(userRepository.countByRole(RoleName.ROLE_STUDENT));
        res.setTodayAppointments(appointmentRepository.countByBookingDate(today));
        res.setWaitingAppointments(appointmentRepository.countByBookingDateAndStatus(today, AppointmentStatus.WAITING));
        res.setServingAppointments(appointmentRepository.countByBookingDateAndStatus(today, AppointmentStatus.SERVING));
        res.setCompletedAppointments(appointmentRepository.countByStatus(AppointmentStatus.COMPLETED));
        res.setCancelledAppointments(appointmentRepository.countByStatus(AppointmentStatus.CANCELLED));
        res.setTotalAppointments(appointmentRepository.count());

        List<ServiceResponse> serviceQueues = serviceManagementService.getAllServicesForAdmin();
        res.setServiceQueues(serviceQueues);

        List<Object[]> distribution = appointmentRepository.countByServiceDistribution();
        if (!distribution.isEmpty()) {
            Object[] top = distribution.get(0);
            res.setMostUsedServiceName((String) top[1]);
            res.setMostUsedServiceCount(((Number) top[3]).longValue());
        } else {
            res.setMostUsedServiceName("No bookings yet");
            res.setMostUsedServiceCount(0);
        }

        List<AppointmentResponse> recent = appointmentRepository.searchAppointments(null, null, null, "")
                .stream()
                .limit(8)
                .map(this::mapWithQueue)
                .toList();
        res.setRecentAppointments(recent);

        return res;
    }

    @Transactional(readOnly = true)
    public List<AnalyticsResponse.DailyPoint> getDailyAnalytics(int days) {
        int clampedDays = Math.max(1, Math.min(days, 30));
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(clampedDays - 1L);

        List<Object[]> rows = appointmentRepository.countDailyBetween(start, end);
        Map<LocalDate, Long> countMap = new HashMap<>();
        for (Object[] row : rows) {
            LocalDate date = (LocalDate) row[0];
            long count = ((Number) row[1]).longValue();
            countMap.put(date, count);
        }

        List<AnalyticsResponse.DailyPoint> result = new ArrayList<>();
        for (int i = 0; i < clampedDays; i++) {
            LocalDate d = start.plusDays(i);
            result.add(new AnalyticsResponse.DailyPoint(d.toString(), countMap.getOrDefault(d, 0L)));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<AnalyticsResponse.ServiceDistributionPoint> getServiceAnalytics() {
        List<Object[]> rows = appointmentRepository.countByServiceDistribution();
        List<AnalyticsResponse.ServiceDistributionPoint> result = new ArrayList<>();
        for (Object[] row : rows) {
            Long id = ((Number) row[0]).longValue();
            String name = (String) row[1];
            String code = (String) row[2];
            long count = ((Number) row[3]).longValue();
            result.add(new AnalyticsResponse.ServiceDistributionPoint(id, name, code, count));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getPublicStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("activeServices", serviceRepository.findByActiveTrueOrderByNameAsc().size());
        stats.put("registeredStudents", userRepository.countByRole(RoleName.ROLE_STUDENT));
        stats.put("totalAppointments", appointmentRepository.count());
        stats.put("completedAppointments", appointmentRepository.countByStatus(AppointmentStatus.COMPLETED));
        stats.put("activeTokens", appointmentRepository.countByStatusIn(
                List.of(AppointmentStatus.WAITING, AppointmentStatus.SERVING)));
        return stats;
    }

    private AppointmentResponse mapWithQueue(Appointment a) {
        long peopleAhead = 0;
        if (a.getStatus() == AppointmentStatus.WAITING) {
            peopleAhead = appointmentRepository.countPeopleAhead(
                    a.getService().getId(), a.getBookingDate(), a.getTokenSequence());
        }
        return DtoMapper.toAppointmentResponse(a, peopleAhead);
    }
}
