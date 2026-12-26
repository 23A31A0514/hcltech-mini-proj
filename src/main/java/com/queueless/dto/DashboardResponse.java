package com.queueless.dto;

import java.util.List;

public class DashboardResponse {
    // Student Dashboard fields
    private String welcomeName;
    private long totalAppointments;
    private long activeTokens;
    private long completedAppointments;
    private long cancelledAppointments;
    private List<AppointmentResponse> activeAppointments;
    private List<AppointmentResponse> recentAppointments;
    private List<ServiceResponse> availableServices;

    // Admin Dashboard fields
    private long totalStudents;
    private long todayAppointments;
    private long waitingAppointments;
    private long servingAppointments;
    private String mostUsedServiceName;
    private long mostUsedServiceCount;
    private List<ServiceResponse> serviceQueues;

    public String getWelcomeName() {
        return welcomeName;
    }

    public void setWelcomeName(String welcomeName) {
        this.welcomeName = welcomeName;
    }

    public long getTotalAppointments() {
        return totalAppointments;
    }

    public void setTotalAppointments(long totalAppointments) {
        this.totalAppointments = totalAppointments;
    }

    public long getActiveTokens() {
        return activeTokens;
    }

    public void setActiveTokens(long activeTokens) {
        this.activeTokens = activeTokens;
    }

    public long getCompletedAppointments() {
        return completedAppointments;
    }

    public void setCompletedAppointments(long completedAppointments) {
        this.completedAppointments = completedAppointments;
    }

    public long getCancelledAppointments() {
        return cancelledAppointments;
    }

    public void setCancelledAppointments(long cancelledAppointments) {
        this.cancelledAppointments = cancelledAppointments;
    }

    public List<AppointmentResponse> getActiveAppointments() {
        return activeAppointments;
    }

    public void setActiveAppointments(List<AppointmentResponse> activeAppointments) {
        this.activeAppointments = activeAppointments;
    }

    public List<AppointmentResponse> getRecentAppointments() {
        return recentAppointments;
    }

    public void setRecentAppointments(List<AppointmentResponse> recentAppointments) {
        this.recentAppointments = recentAppointments;
    }

    public List<ServiceResponse> getAvailableServices() {
        return availableServices;
    }

    public void setAvailableServices(List<ServiceResponse> availableServices) {
        this.availableServices = availableServices;
    }

    public long getTotalStudents() {
        return totalStudents;
    }

    public void setTotalStudents(long totalStudents) {
        this.totalStudents = totalStudents;
    }

    public long getTodayAppointments() {
        return todayAppointments;
    }

    public void setTodayAppointments(long todayAppointments) {
        this.todayAppointments = todayAppointments;
    }

    public long getWaitingAppointments() {
        return waitingAppointments;
    }

    public void setWaitingAppointments(long waitingAppointments) {
        this.waitingAppointments = waitingAppointments;
    }

    public long getServingAppointments() {
        return servingAppointments;
    }

    public void setServingAppointments(long servingAppointments) {
        this.servingAppointments = servingAppointments;
    }

    public String getMostUsedServiceName() {
        return mostUsedServiceName;
    }

    public void setMostUsedServiceName(String mostUsedServiceName) {
        this.mostUsedServiceName = mostUsedServiceName;
    }

    public long getMostUsedServiceCount() {
        return mostUsedServiceCount;
    }

    public void setMostUsedServiceCount(long mostUsedServiceCount) {
        this.mostUsedServiceCount = mostUsedServiceCount;
    }

    public List<ServiceResponse> getServiceQueues() {
        return serviceQueues;
    }

    public void setServiceQueues(List<ServiceResponse> serviceQueues) {
        this.serviceQueues = serviceQueues;
    }
}
