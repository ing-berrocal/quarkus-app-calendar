package com.calendario.app.model.request;

import jakarta.validation.constraints.NotNull;

public class ServiceInstanceRequest {

    @NotNull
    private Long employeeId;

    @NotNull
    private Boolean state;

    public Long getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(Long employeeId) {
        this.employeeId = employeeId;
    }

    public Boolean getState() {
        return state;
    }

    public void setState(Boolean state) {
        this.state = state;
    }
}
