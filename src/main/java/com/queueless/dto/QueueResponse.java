package com.queueless.dto;

import com.queueless.entity.AppointmentStatus;
import java.time.LocalDate;
import java.util.List;

public class QueueResponse {
    private Long serviceId;
    private String serviceCode;
    private String serviceName;
    private String serviceIcon;
    private LocalDate date;
    private Integer averageProcessingMinutes;
    private boolean activeQueue;
    private String currentlyServingToken;
    private Long currentlyServingAppointmentId;
    private String currentlyServingStudentName;
    private long waitingCount;
    private long completedCount;
    private long cancelledCount;
    private String nextToken;
    private String myTokenNumber;
    private Long myAppointmentId;
    private AppointmentStatus myStatus;
    private long peopleAhead;
    private long estimatedWaitMinutes;
    private int progressPercent;
    private String queueMessage;
    private List<QueueEntry> waitingList;

    public static class QueueEntry {
        private Long appointmentId;
        private String tokenNumber;
        private String studentName;
        private String studentId;
        private AppointmentStatus status;
        private String bookingTime;
        private long position;

        public Long getAppointmentId() {
            return appointmentId;
        }

        public void setAppointmentId(Long appointmentId) {
            this.appointmentId = appointmentId;
        }

        public String getTokenNumber() {
            return tokenNumber;
        }

        public void setTokenNumber(String tokenNumber) {
            this.tokenNumber = tokenNumber;
        }

        public String getStudentName() {
            return studentName;
        }

        public void setStudentName(String studentName) {
            this.studentName = studentName;
        }

        public String getStudentId() {
            return studentId;
        }

        public void setStudentId(String studentId) {
            this.studentId = studentId;
        }

        public AppointmentStatus getStatus() {
            return status;
        }

        public void setStatus(AppointmentStatus status) {
            this.status = status;
        }

        public String getBookingTime() {
            return bookingTime;
        }

        public void setBookingTime(String bookingTime) {
            this.bookingTime = bookingTime;
        }

        public long getPosition() {
            return position;
        }

        public void setPosition(long position) {
            this.position = position;
        }
    }

    public Long getServiceId() {
        return serviceId;
    }

    public void setServiceId(Long serviceId) {
        this.serviceId = serviceId;
    }

    public String getServiceCode() {
        return serviceCode;
    }

    public void setServiceCode(String serviceCode) {
        this.serviceCode = serviceCode;
    }

    public String getServiceName() {
        return serviceName;
    }

    public void setServiceName(String serviceName) {
        this.serviceName = serviceName;
    }

    public String getServiceIcon() {
        return serviceIcon;
    }

    public void setServiceIcon(String serviceIcon) {
        this.serviceIcon = serviceIcon;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public Integer getAverageProcessingMinutes() {
        return averageProcessingMinutes;
    }

    public void setAverageProcessingMinutes(Integer averageProcessingMinutes) {
        this.averageProcessingMinutes = averageProcessingMinutes;
    }

    public boolean isActiveQueue() {
        return activeQueue;
    }

    public void setActiveQueue(boolean activeQueue) {
        this.activeQueue = activeQueue;
    }

    public String getCurrentlyServingToken() {
        return currentlyServingToken;
    }

    public void setCurrentlyServingToken(String currentlyServingToken) {
        this.currentlyServingToken = currentlyServingToken;
    }

    public Long getCurrentlyServingAppointmentId() {
        return currentlyServingAppointmentId;
    }

    public void setCurrentlyServingAppointmentId(Long currentlyServingAppointmentId) {
        this.currentlyServingAppointmentId = currentlyServingAppointmentId;
    }

    public String getCurrentlyServingStudentName() {
        return currentlyServingStudentName;
    }

    public void setCurrentlyServingStudentName(String currentlyServingStudentName) {
        this.currentlyServingStudentName = currentlyServingStudentName;
    }

    public long getWaitingCount() {
        return waitingCount;
    }

    public void setWaitingCount(long waitingCount) {
        this.waitingCount = waitingCount;
    }

    public long getCompletedCount() {
        return completedCount;
    }

    public void setCompletedCount(long completedCount) {
        this.completedCount = completedCount;
    }

    public long getCancelledCount() {
        return cancelledCount;
    }

    public void setCancelledCount(long cancelledCount) {
        this.cancelledCount = cancelledCount;
    }

    public String getNextToken() {
        return nextToken;
    }

    public void setNextToken(String nextToken) {
        this.nextToken = nextToken;
    }

    public String getMyTokenNumber() {
        return myTokenNumber;
    }

    public void setMyTokenNumber(String myTokenNumber) {
        this.myTokenNumber = myTokenNumber;
    }

    public Long getMyAppointmentId() {
        return myAppointmentId;
    }

    public void setMyAppointmentId(Long myAppointmentId) {
        this.myAppointmentId = myAppointmentId;
    }

    public AppointmentStatus getMyStatus() {
        return myStatus;
    }

    public void setMyStatus(AppointmentStatus myStatus) {
        this.myStatus = myStatus;
    }

    public long getPeopleAhead() {
        return peopleAhead;
    }

    public void setPeopleAhead(long peopleAhead) {
        this.peopleAhead = peopleAhead;
    }

    public long getEstimatedWaitMinutes() {
        return estimatedWaitMinutes;
    }

    public void setEstimatedWaitMinutes(long estimatedWaitMinutes) {
        this.estimatedWaitMinutes = estimatedWaitMinutes;
    }

    public int getProgressPercent() {
        return progressPercent;
    }

    public void setProgressPercent(int progressPercent) {
        this.progressPercent = progressPercent;
    }

    public String getQueueMessage() {
        return queueMessage;
    }

    public void setQueueMessage(String queueMessage) {
        this.queueMessage = queueMessage;
    }

    public List<QueueEntry> getWaitingList() {
        return waitingList;
    }

    public void setWaitingList(List<QueueEntry> waitingList) {
        this.waitingList = waitingList;
    }
}
