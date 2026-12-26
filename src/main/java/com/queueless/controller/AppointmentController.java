package com.queueless.controller;

import com.queueless.dto.AppointmentRequest;
import com.queueless.dto.AppointmentResponse;
import com.queueless.entity.User;
import com.queueless.service.AppointmentService;
import com.queueless.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;
    private final AuthService authService;

    public AppointmentController(AppointmentService appointmentService, AuthService authService) {
        this.appointmentService = appointmentService;
        this.authService = authService;
    }

    @PostMapping("/book")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<AppointmentResponse> book(Authentication authentication,
                                                    @Valid @RequestBody AppointmentRequest request) {
        User student = authService.getCurrentUser(authentication);
        AppointmentResponse response = appointmentService.bookAppointment(student, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<List<AppointmentResponse>> myAppointments(Authentication authentication) {
        User student = authService.getCurrentUser(authentication);
        return ResponseEntity.ok(appointmentService.getMyAppointments(student));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AppointmentResponse> getById(@PathVariable Long id, Authentication authentication) {
        User currentUser = authService.getCurrentUser(authentication);
        return ResponseEntity.ok(appointmentService.getAppointmentById(id, currentUser));
    }

    @PutMapping("/{id}/cancel")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<AppointmentResponse> cancel(@PathVariable Long id, Authentication authentication) {
        User student = authService.getCurrentUser(authentication);
        return ResponseEntity.ok(appointmentService.cancelByStudent(id, student));
    }
}
