package com.calendario.persistence.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import com.calendario.persistence.employee.EmployeeEntity;
import com.calendario.persistence.employee.EmployeeRepository;
import com.calendario.app.model.ServiceInstanceState;

import io.quarkus.test.InjectMock;
import io.quarkus.test.component.QuarkusComponentTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

@QuarkusComponentTest
class ServiceRepositoryTest {

    @Inject
    ServiceRepository repository;

    @InjectMock
    ServiceInstanceEntityRepository serviceInstances;

    @InjectMock
    EmployeeRepository employees;

    @Test
    void editServiceInstanceUpdatesEmployeeAndStatus() {
        ServiceInstanceEntity instance = new ServiceInstanceEntity();
        instance.setId(1L);
        instance.setState(ServiceInstanceState.ACTIVE);

        EmployeeEntity employee = new EmployeeEntity();
        employee.setId(7L);
        employee.setFullName("John Doe");

        when(serviceInstances.findByIdOptional(1L)).thenReturn(Optional.of(instance));
        when(employees.findByIdOptional(7L)).thenReturn(Optional.of(employee));

        var result = repository.editServiceInstance(1L, 7L, ServiceInstanceState.INACTIVE);

        assertTrue(result.isPresent());
        assertEquals("John Doe", result.get().employeeName());
        assertEquals(7L, result.get().employeeId());
        assertEquals(ServiceInstanceState.INACTIVE, result.get().status());
        assertEquals(employee, instance.getEmployee());
        verify(serviceInstances).persistAndFlush(instance);
    }

    @Test
    void editServiceInstanceReturnsEmptyWhenInstanceOrEmployeeIsMissing() {
        when(serviceInstances.findByIdOptional(99L)).thenReturn(Optional.empty());
        assertTrue(repository.editServiceInstance(99L, 7L, ServiceInstanceState.ACTIVE).isEmpty());

        ServiceInstanceEntity instance = new ServiceInstanceEntity();
        instance.setId(1L);
        when(serviceInstances.findByIdOptional(1L)).thenReturn(Optional.of(instance));
        when(employees.findByIdOptional(99L)).thenReturn(Optional.empty());
        assertTrue(repository.editServiceInstance(1L, 99L, ServiceInstanceState.ACTIVE).isEmpty());
    }
}
