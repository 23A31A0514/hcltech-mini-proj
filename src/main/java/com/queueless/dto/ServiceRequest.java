package com.queueless.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class ServiceRequest {

    @NotBlank(message = "Service code is required (e.g., EXM, LIB).")
    @Pattern(regexp = "^[A-Za-z]{2,6}$", message = "Service code must be 2 to 6 letters.")
    private String code;

    @NotBlank(message = "Service name is required.")
    @Size(min = 2, max = 100, message = "Service name must be between 2 and 100 characters.")
    private String name;

    @NotBlank(message = "Service description is required.")
    @Size(min = 5, max = 500, message = "Description must be between 5 and 500 characters.")
    private String description;

    @Size(max = 60, message = "Icon class cannot exceed 60 characters.")
    private String icon = "bi-building";

    @NotNull(message = "Average processing time is required.")
    @Min(value = 1, message = "Average processing time must be at least 1 minute.")
    @Max(value = 180, message = "Average processing time cannot exceed 180 minutes.")
    private Integer averageProcessingMinutes;

    @NotNull(message = "Maximum daily capacity is required.")
    @Min(value = 1, message = "Daily capacity must be at least 1.")
    @Max(value = 1000, message = "Daily capacity cannot exceed 1000.")
    private Integer dailyCapacity;

    private Boolean active = true;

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

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }
}
