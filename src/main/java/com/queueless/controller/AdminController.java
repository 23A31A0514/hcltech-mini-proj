package com.queueless.controller;

import com.queueless.dto.AppointmentResponse;
import com.queueless.dto.DashboardResponse;
import com.queueless.dto.ServiceRequest;
import com.queueless.dto.ServiceResponse;
import com.queueless.dto.StudentSummaryResponse;
import com.queueless.entity.AppointmentStatus;
import com.queueless.service.AnalyticsService;
import com.queueless.service.AppointmentService;
import com.queueless.service.QueueService;
import com.queueless.service.ServiceManagementService;
import com.queueless.service.StudentService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AnalyticsService analyticsService;
    private final ServiceManagementService serviceManagementService;
    private final AppointmentService appointmentService;
    private final QueueService queueService;
    private final StudentService studentService;

    public AdminController(AnalyticsService analyticsService,
                           ServiceManagementService serviceManagementService,
                           AppointmentService appointmentService,
                           QueueService queueService,
                           StudentService studentService) {
        this.analyticsService = analyticsService;
        this.serviceManagementService = serviceManagementService;
        this.appointmentService = appointmentService;
        this.queueService = queueService;
        this.studentService = studentService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<DashboardResponse> dashboard() {
        return ResponseEntity.ok(analyticsService.getAdminDashboard());
    }

    // ---- Service Management ----
    @GetMapping("/services")
    public ResponseEntity<List<ServiceResponse>> getAllServices() {
        return ResponseEntity.ok(serviceManagementService.getAllServicesForAdmin());
    }

    @PostMapping("/services")
    public ResponseEntity<ServiceResponse> createService(@Valid @RequestBody ServiceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(serviceManagementService.createService(request));
    }

    @PutMapping("/services/{id}")
    public ResponseEntity<ServiceResponse> updateService(@PathVariable Long id,
                                                         @Valid @RequestBody ServiceRequest request) {
        return ResponseEntity.ok(serviceManagementService.updateService(id, request));
    }

    @DeleteMapping("/services/{id}")
    public ResponseEntity<Map<String, String>> deleteService(@PathVariable Long id) {
        serviceManagementService.deleteService(id);
        return ResponseEntity.ok(Map.of("message", "Service deleted successfully."));
    }

    // ---- Appointments & Queue Control ----
    @GetMapping("/appointments")
    public ResponseEntity<List<AppointmentResponse>> getAppointments(
            @RequestParam(required = false) Long serviceId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) AppointmentStatus status,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(appointmentService.searchAppointmentsForAdmin(serviceId, date, status, search));
    }

    @PostMapping("/queue/{serviceId}/next")
    public ResponseEntity<AppointmentResponse> callNextToken(
            @PathVariable Long serviceId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(queueService.callNextToken(serviceId, date));
    }

    @PostMapping("/appointments/{id}/complete")
    public ResponseEntity<AppointmentResponse> completeAppointment(@PathVariable Long id) {
        return ResponseEntity.ok(appointmentService.completeAppointment(id));
    }

    @PostMapping("/appointments/{id}/cancel")
    public ResponseEntity<AppointmentResponse> cancelAppointment(@PathVariable Long id) {
        return ResponseEntity.ok(appointmentService.cancelByAdmin(id));
    }

    // ---- Student Management ----
    @GetMapping("/students")
    public ResponseEntity<List<StudentSummaryResponse>> getStudents(
            @RequestParam(required = false) String department,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(studentService.getAllStudentsForAdmin(department, search));
    }

    @GetMapping("/students/{id}")
    public ResponseEntity<StudentSummaryResponse> getStudentById(@PathVariable Long id) {
        return ResponseEntity.ok(studentService.getStudentByIdForAdmin(id));
    }

    @GetMapping("/students/{id}/appointments")
    public ResponseEntity<List<AppointmentResponse>> getStudentAppointments(@PathVariable Long id) {
        return ResponseEntity.ok(studentService.getStudentAppointmentsForAdmin(id));
    }

    @PutMapping("/students/{id}/status")
    public ResponseEntity<StudentSummaryResponse> updateStudentStatus(@PathVariable Long id,
                                                                      @RequestBody Map<String, Boolean> body) {
        Boolean enabled = body.get("enabled");
        if (enabled == null) {
            throw new IllegalArgumentException("Field 'enabled' (true/false) is required.");
        }
        return ResponseEntity.ok(studentService.updateStudentStatus(id, enabled));
    }
}
