package com.calendario.app.service;

import com.calendario.app.model.Employee;

import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class EmployeeManager {

    @Inject
    private EmployeeResource employeeResource;

    public List<Employee> listEmployees(String tenantId) {
        return employeeResource.listEmployees(tenantId);
    }

    public boolean updateEmployeeName(String tenantId, Long id, String fullName) {
        return employeeResource.updateEmployeeName(tenantId, id, fullName);
    }

    public Long createEmployee(String tenantId, Employee employee) {
        return employeeResource.addEmployee(tenantId, employee);
    }
}
