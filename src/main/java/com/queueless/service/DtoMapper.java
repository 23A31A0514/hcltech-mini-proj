package com.queueless.service;

import com.queueless.dto.AppointmentResponse;
import com.queueless.dto.AuthResponse;
import com.queueless.dto.ServiceResponse;
import com.queueless.dto.StudentSummaryResponse;
import com.queueless.entity.Appointment;
import com.queueless.entity.CollegeService;
import com.queueless.entity.User;

import java.util.List;

public final class DtoMapper {

    private DtoMapper() {
    }

    public static AuthResponse toAuthResponse(User user, String message) {
        AuthResponse res = new AuthResponse();
        res.setId(user.getId());
        res.setFullName(user.getFullName());
        res.setStudentId(user.getStudentId());
        res.setEmail(user.getEmail());
        res.setPhone(user.getPhone());
        res.setDepartment(user.getDepartment());
        res.setYearOfStudy(user.getYearOfStudy());
        res.setEnabled(user.isEnabled());
        res.setCreatedAt(user.getCreatedAt());
        List<String> roles = user.getRoles().stream()
                .map(r -> r.getName().name())
                .sorted()
                .toList();
        res.setRoles(roles);
        res.setMessage(message);
        return res;
    }

    public static ServiceResponse toServiceResponse(CollegeService service,
                                                    long todayBookedCount,
                                                    long waitingCount,
                                                    String currentlyServingToken,
                                                    long totalAppointments) {
        ServiceResponse res = new ServiceResponse();
        res.setId(service.getId());
        res.setCode(service.getCode());
        res.setName(service.getName());
        res.setDescription(service.getDescription());
        res.setIcon(service.getIcon());
        res.setAverageProcessingMinutes(service.getAverageProcessingMinutes());
        res.setDailyCapacity(service.getDailyCapacity());
        res.setActive(service.isActive());
        res.setCreatedAt(service.getCreatedAt());
        res.setTodayBookedCount(todayBookedCount);
        res.setWaitingCount(waitingCount);
        res.setCurrentlyServingToken(currentlyServingToken);
        res.setTotalAppointments(totalAppointments);
        return res;
    }

    public static AppointmentResponse toAppointmentResponse(Appointment a, long peopleAhead) {
        AppointmentResponse res = new AppointmentResponse();
        res.setId(a.getId());
        res.setTokenNumber(a.getTokenNumber());
        res.setTokenSequence(a.getTokenSequence());
        res.setBookingDate(a.getBookingDate());
        res.setBookingTime(a.getBookingTime());
        res.setStatus(a.getStatus());
        res.setUserId(a.getUser().getId());
        res.setStudentName(a.getUser().getFullName());
        res.setStudentId(a.getUser().getStudentId());
        res.setStudentEmail(a.getUser().getEmail());
        res.setStudentDepartment(a.getUser().getDepartment());
        res.setServiceId(a.getService().getId());
        res.setServiceCode(a.getService().getCode());
        res.setServiceName(a.getService().getName());
        res.setServiceIcon(a.getService().getIcon());
        res.setAverageProcessingMinutes(a.getService().getAverageProcessingMinutes());
        res.setPeopleAhead(peopleAhead);
        res.setEstimatedWaitMinutes(peopleAhead * a.getService().getAverageProcessingMinutes());
        res.setNotes(a.getNotes());
        res.setCreatedAt(a.getCreatedAt());
        res.setServingAt(a.getServingAt());
        res.setCompletedAt(a.getCompletedAt());
        res.setCancelledAt(a.getCancelledAt());
        return res;
    }

    public static StudentSummaryResponse toStudentSummary(User user, long totalAppointments) {
        StudentSummaryResponse res = new StudentSummaryResponse();
        res.setId(user.getId());
        res.setFullName(user.getFullName());
        res.setStudentId(user.getStudentId());
        res.setEmail(user.getEmail());
        res.setPhone(user.getPhone());
        res.setDepartment(user.getDepartment());
        res.setYearOfStudy(user.getYearOfStudy());
        res.setEnabled(user.isEnabled());
        res.setTotalAppointments(totalAppointments);
        res.setCreatedAt(user.getCreatedAt());
        return res;
    }
}
