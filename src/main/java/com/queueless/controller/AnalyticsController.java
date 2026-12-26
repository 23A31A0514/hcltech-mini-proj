package com.queueless.controller;

import com.queueless.dto.AnalyticsResponse;
import com.queueless.service.AnalyticsService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/api/public/stats")
    public ResponseEntity<Map<String, Object>> publicStats() {
        return ResponseEntity.ok(analyticsService.getPublicStats());
    }

    @GetMapping("/api/admin/analytics/daily")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<AnalyticsResponse.DailyPoint>> daily(
            @RequestParam(defaultValue = "7") int days) {
        return ResponseEntity.ok(analyticsService.getDailyAnalytics(days));
    }

    @GetMapping("/api/admin/analytics/services")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<AnalyticsResponse.ServiceDistributionPoint>> services() {
        return ResponseEntity.ok(analyticsService.getServiceAnalytics());
    }
}
