package com.queueless.controller;

import com.queueless.dto.AuthResponse;
import com.queueless.dto.ChangePasswordRequest;
import com.queueless.dto.DashboardResponse;
import com.queueless.dto.ProfileUpdateRequest;
import com.queueless.entity.User;
import com.queueless.service.AuthService;
import com.queueless.service.StudentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/student")
@PreAuthorize("hasRole('STUDENT')")
public class StudentController {

    private final AuthService authService;
    private final StudentService studentService;

    public StudentController(AuthService authService, StudentService studentService) {
        this.authService = authService;
        this.studentService = studentService;
    }

    @GetMapping("/profile")
    public ResponseEntity<AuthResponse> getProfile(Authentication authentication) {
        User student = authService.getCurrentUser(authentication);
        return ResponseEntity.ok(studentService.getProfile(student));
    }

    @PutMapping("/profile")
    public ResponseEntity<AuthResponse> updateProfile(Authentication authentication,
                                                      @Valid @RequestBody ProfileUpdateRequest request) {
        User student = authService.getCurrentUser(authentication);
        return ResponseEntity.ok(studentService.updateProfile(student, request));
    }

    @PutMapping("/password")
    public ResponseEntity<Map<String, String>> changePassword(Authentication authentication,
                                                              @Valid @RequestBody ChangePasswordRequest request) {
        User student = authService.getCurrentUser(authentication);
        studentService.changePassword(student, request);
        return ResponseEntity.ok(Map.of("message", "Password updated successfully."));
    }

    @GetMapping("/dashboard")
    public ResponseEntity<DashboardResponse> getDashboard(Authentication authentication) {
        User student = authService.getCurrentUser(authentication);
        return ResponseEntity.ok(studentService.getStudentDashboard(student));
    }
}
