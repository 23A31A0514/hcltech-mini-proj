package com.queueless.dto;

import java.time.LocalDateTime;

public class ServiceResponse {
    private Long id;
    private String code;
    private String name;
    private String description;
    private String icon;
    private Integer averageProcessingMinutes;
    private Integer dailyCapacity;
    private boolean active;
    private LocalDateTime createdAt;
    private long todayBookedCount;
    private long waitingCount;
    private String currentlyServingToken;
    private long totalAppointments;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }

    public Integer getAverageProcessingMinutes() {
        return averageProcessingMinutes;
    }

    public void setAverageProcessingMinutes(Integer averageProcessingMinutes) {
        this.averageProcessingMinutes = averageProcessingMinutes;
    }

    public Integer getDailyCapacity() {
        return dailyCapacity;
    }

    public void setDailyCapacity(Integer dailyCapacity) {
        this.dailyCapacity = dailyCapacity;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public long getTodayBookedCount() {
        return todayBookedCount;
    }

    public void setTodayBookedCount(long todayBookedCount) {
        this.todayBookedCount = todayBookedCount;
    }

    public long getWaitingCount() {
        return waitingCount;
    }

    public void setWaitingCount(long waitingCount) {
        this.waitingCount = waitingCount;
    }

    public String getCurrentlyServingToken() {
        return currentlyServingToken;
    }

    public void setCurrentlyServingToken(String currentlyServingToken) {
        this.currentlyServingToken = currentlyServingToken;
    }

    public long getTotalAppointments() {
        return totalAppointments;
    }

    public void setTotalAppointments(long totalAppointments) {
        this.totalAppointments = totalAppointments;
    }
}
