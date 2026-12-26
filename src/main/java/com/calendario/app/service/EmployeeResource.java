package com.calendario.app.service;

import com.calendario.app.model.Employee;
import com.calendario.persistence.employee.EmployeeEntity;
import com.calendario.persistence.employee.EmployeeRepository;
import com.calendario.persistence.empresa.EmpresaRepository;

import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.NotFoundException;

@ApplicationScoped
public class EmployeeResource {

    private final EmployeeRepository employeeRepository;
    private final EmpresaRepository empresaRepository;

    public EmployeeResource(EmployeeRepository employeeRepository, EmpresaRepository empresaRepository) {
        this.employeeRepository = employeeRepository;
        this.empresaRepository = empresaRepository;
    }

    public List<Employee> listEmployees(String tenantId) {
        return employeeRepository.list("tenant", tenantId).stream()
                .map(e -> new Employee(e.getId(), e.getFullName()))
                .toList();
    }

    @Transactional
    public boolean updateEmployeeName(String tenantId, Long id, String fullName) {
        EmployeeEntity entity = employeeRepository.find("id = ?1 and tenant = ?2", id, tenantId).firstResult();
        if (entity == null) {
            return false;
        }
        entity.setFullName(fullName);
        return true;
    }

    @Transactional
    public Long addEmployee(String tenantId, Employee employee) {
        if (!empresaRepository.tenantExists(tenantId)) {
            throw new NotFoundException("Tenant not found");
        }
        var entity = new EmployeeEntity();

        entity.setTenant(tenantId);
        entity.setFullName(employee.fullName());
        entity.setState(Boolean.TRUE);

        employeeRepository.persist(entity);
        return entity.getId();
    }

}
