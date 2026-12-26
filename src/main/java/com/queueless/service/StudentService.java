package com.queueless.service;

import com.queueless.dto.AppointmentResponse;
import com.queueless.dto.AuthResponse;
import com.queueless.dto.ChangePasswordRequest;
import com.queueless.dto.DashboardResponse;
import com.queueless.dto.ProfileUpdateRequest;
import com.queueless.dto.ServiceResponse;
import com.queueless.dto.StudentSummaryResponse;
import com.queueless.entity.Appointment;
import com.queueless.entity.AppointmentStatus;
import com.queueless.entity.RoleName;
import com.queueless.entity.User;
import com.queueless.exception.BusinessException;
import com.queueless.exception.ResourceNotFoundException;
import com.queueless.repository.AppointmentRepository;
import com.queueless.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class StudentService {

    private final UserRepository userRepository;
    private final AppointmentRepository appointmentRepository;
    private final ServiceManagementService serviceManagementService;
    private final PasswordEncoder passwordEncoder;

    public StudentService(UserRepository userRepository,
                          AppointmentRepository appointmentRepository,
                          ServiceManagementService serviceManagementService,
                          PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.appointmentRepository = appointmentRepository;
        this.serviceManagementService = serviceManagementService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public AuthResponse getProfile(User student) {
        return DtoMapper.toAuthResponse(student, "Profile loaded.");
    }

    @Transactional
    public AuthResponse updateProfile(User student, ProfileUpdateRequest req) {
        student.setFullName(req.getFullName().trim());
        student.setPhone(req.getPhone().trim());
        student.setDepartment(req.getDepartment().trim());
        student.setYearOfStudy(req.getYearOfStudy().trim());
        User saved = userRepository.save(student);
        return DtoMapper.toAuthResponse(saved, "Profile updated successfully.");
    }

    @Transactional
    public void changePassword(User student, ChangePasswordRequest req) {
        if (!passwordEncoder.matches(req.getCurrentPassword(), student.getPassword())) {
            throw new BusinessException("Current password is incorrect.");
        }
        if (!req.getNewPassword().equals(req.getConfirmPassword())) {
            throw new BusinessException("New password and confirm password do not match.");
        }
        if (passwordEncoder.matches(req.getNewPassword(), student.getPassword())) {
            throw new BusinessException("New password must be different from your current password.");
        }
        student.setPassword(passwordEncoder.encode(req.getNewPassword()));
        userRepository.save(student);
    }

    @Transactional(readOnly = true)
    public DashboardResponse getStudentDashboard(User student) {
        Long userId = student.getId();
        List<Appointment> allAppointments =
                appointmentRepository.findByUserIdOrderByBookingDateDescTokenSequenceDesc(userId);

        long activeTokens = allAppointments.stream()
                .filter(a -> a.getStatus() == AppointmentStatus.WAITING || a.getStatus() == AppointmentStatus.SERVING)
                .count();
        long completed = allAppointments.stream()
                .filter(a -> a.getStatus() == AppointmentStatus.COMPLETED)
                .count();
        long cancelled = allAppointments.stream()
                .filter(a -> a.getStatus() == AppointmentStatus.CANCELLED)
                .count();

        List<AppointmentResponse> activeList = allAppointments.stream()
                .filter(a -> a.getStatus() == AppointmentStatus.WAITING || a.getStatus() == AppointmentStatus.SERVING)
                .map(this::mapWithQueueInfo)
                .toList();

        List<AppointmentResponse> recentList = allAppointments.stream()
                .limit(6)
                .map(this::mapWithQueueInfo)
                .toList();

        List<ServiceResponse> services = serviceManagementService.getActiveServices();

        DashboardResponse res = new DashboardResponse();
        res.setWelcomeName(student.getFullName());
        res.setTotalAppointments(allAppointments.size());
        res.setActiveTokens(activeTokens);
        res.setCompletedAppointments(completed);
        res.setCancelledAppointments(cancelled);
        res.setActiveAppointments(activeList);
        res.setRecentAppointments(recentList);
        res.setAvailableServices(services);
        return res;
    }

    @Transactional(readOnly = true)
    public List<StudentSummaryResponse> getAllStudentsForAdmin(String department, String search) {
        List<User> students = userRepository.searchUsersByRole(
                RoleName.ROLE_STUDENT,
                department == null ? "" : department.trim(),
                search == null ? "" : search.trim()
        );
        return students.stream()
                .map(u -> DtoMapper.toStudentSummary(u, appointmentRepository.countByUserId(u.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public StudentSummaryResponse getStudentByIdForAdmin(Long id) {
        User student = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found."));
        if (!student.hasRole(RoleName.ROLE_STUDENT)) {
            throw new ResourceNotFoundException("Student record not found.");
        }
        return DtoMapper.toStudentSummary(student, appointmentRepository.countByUserId(student.getId()));
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> getStudentAppointmentsForAdmin(Long id) {
        User student = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found."));
        return appointmentRepository.findByUserIdOrderByBookingDateDescTokenSequenceDesc(student.getId())
                .stream()
                .map(this::mapWithQueueInfo)
                .toList();
    }

    @Transactional
    public StudentSummaryResponse updateStudentStatus(Long id, boolean enabled) {
        User student = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found."));
        if (!student.hasRole(RoleName.ROLE_STUDENT)) {
            throw new BusinessException("Cannot change status for non-student accounts via this endpoint.");
        }
        student.setEnabled(enabled);
        User saved = userRepository.save(student);
        return DtoMapper.toStudentSummary(saved, appointmentRepository.countByUserId(saved.getId()));
    }

    private AppointmentResponse mapWithQueueInfo(Appointment a) {
        long peopleAhead = 0;
        if (a.getStatus() == AppointmentStatus.WAITING) {
            peopleAhead = appointmentRepository.countPeopleAhead(
                    a.getService().getId(), a.getBookingDate(), a.getTokenSequence());
        }
        return DtoMapper.toAppointmentResponse(a, peopleAhead);
    }
}
