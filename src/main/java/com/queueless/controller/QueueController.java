package com.queueless.controller;

import com.queueless.dto.QueueResponse;
import com.queueless.entity.User;
import com.queueless.service.AuthService;
import com.queueless.service.QueueService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/queue")
public class QueueController {

    private final QueueService queueService;
    private final AuthService authService;

    public QueueController(QueueService queueService, AuthService authService) {
        this.queueService = queueService;
        this.authService = authService;
    }

    @GetMapping("/service/{serviceId}")
    public ResponseEntity<QueueResponse> getServiceQueue(
            @PathVariable Long serviceId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(queueService.getServiceQueue(serviceId, date));
    }

    @GetMapping("/my-position/{appointmentId}")
    public ResponseEntity<QueueResponse> getMyPosition(@PathVariable Long appointmentId,
                                                       Authentication authentication) {
        User currentUser = authService.getCurrentUser(authentication);
        return ResponseEntity.ok(queueService.getMyQueuePosition(appointmentId, currentUser));
    }
}
