package com.calendario.app.model.request;

import com.calendario.app.model.ServiceInstanceState;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import jakarta.validation.constraints.NotNull;

public class ServiceInstanceRequest {

    private Long serviceId;

    @NotNull
    private Long employeeId;

    @NotNull
    @Schema(description = "Service instance state", enumeration = {"ACTIVE", "INACTIVE", "ALLOW"}, example = "ACTIVE")
    private ServiceInstanceState state;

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

    public ServiceInstanceState getState() {
        return state;
    }

    public void setState(ServiceInstanceState state) {
        this.state = state;
    }
}
