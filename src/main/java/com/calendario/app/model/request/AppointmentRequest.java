package com.calendario.app.model.request;

import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public class AppointmentRequest {

    @FutureOrPresent
    @NotNull
    private LocalDate requestDate;
    @NotNull
    private LocalTime requestTime;
   
    private LocalTime requestTimeEnd;
    @Positive
    private Long serviceId;
    @Positive
    private Long employeeId;
    @Positive
    private Long customerId;
    @Size(max = 10)
    private String tenant;

    public LocalDate getRequestDate() {
        return requestDate;
    }
    public void setRequestDate(LocalDate requestDate) {
        this.requestDate = requestDate;
    }
    public LocalTime getRequestTime() {
        return requestTime;
    }
    public void setRequestTime(LocalTime requestTime) {
        this.requestTime = requestTime;
    }
    public Long getServiceId() {
        return serviceId;
    }
    public void setServiceId(Long serviceId) {
        this.serviceId = serviceId;
    }

    public Long getEmployeeId() {
        return employeeId;
    }
    public void setEmployeeId(Long employeeId) {
        this.employeeId = employeeId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public LocalTime getRequestTimeEnd() {
        return requestTimeEnd;
    }

    public void setRequestTimeEnd(LocalTime requestTimeEnd) {
        this.requestTimeEnd = requestTimeEnd;
    }

    public String getTenant() {
        return tenant;
    }

    public void setTenant(String tenant) {
        this.tenant = tenant;
    }
}