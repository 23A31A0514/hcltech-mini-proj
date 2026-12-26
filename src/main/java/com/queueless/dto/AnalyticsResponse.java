package com.queueless.dto;

import java.util.List;

public class AnalyticsResponse {

    public static class DailyPoint {
        private String date;
        private long count;

        public DailyPoint(String date, long count) {
            this.date = date;
            this.count = count;
        }

        public String getDate() {
            return date;
        }

        public long getCount() {
            return count;
        }
    }

    public static class ServiceDistributionPoint {
        private Long serviceId;
        private String serviceName;
        private String serviceCode;
        private long count;

        public ServiceDistributionPoint(Long serviceId, String serviceName, String serviceCode, long count) {
            this.serviceId = serviceId;
            this.serviceName = serviceName;
            this.serviceCode = serviceCode;
            this.count = count;
        }

        public Long getServiceId() {
            return serviceId;
        }

        public String getServiceName() {
            return serviceName;
        }

        public String getServiceCode() {
            return serviceCode;
        }

        public long getCount() {
            return count;
        }
    }

    private List<DailyPoint> dailyBookings;
    private List<ServiceDistributionPoint> serviceDistribution;

    public List<DailyPoint> getDailyBookings() {
        return dailyBookings;
    }

    public void setDailyBookings(List<DailyPoint> dailyBookings) {
        this.dailyBookings = dailyBookings;
    }

    public List<ServiceDistributionPoint> getServiceDistribution() {
        return serviceDistribution;
    }

    public void setServiceDistribution(List<ServiceDistributionPoint> serviceDistribution) {
        this.serviceDistribution = serviceDistribution;
    }
}
