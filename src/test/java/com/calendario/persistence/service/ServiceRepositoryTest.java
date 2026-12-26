package com.calendario.persistence.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import com.calendario.persistence.employee.EmployeeEntity;
import com.calendario.persistence.employee.EmployeeRepository;
import com.calendario.app.model.ServiceInstanceState;
import com.calendario.app.model.Service;
import com.calendario.persistence.empresa.EmpresaRepository;

import io.quarkus.hibernate.orm.panache.PanacheQuery;
import io.quarkus.test.InjectMock;
import io.quarkus.test.component.QuarkusComponentTest;
import jakarta.inject.Inject;
import jakarta.ws.rs.NotFoundException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

@QuarkusComponentTest
class ServiceRepositoryTest {

    @Inject
    ServiceRepository repository;

    @InjectMock
    ServiceInstanceEntityRepository serviceInstances;

    @InjectMock
    EmployeeRepository employees;

    @InjectMock
    ServiceEntityRepository services;

    @InjectMock
    EmpresaRepository empresas;

    @Test
    void createsServiceWithTenantAndRejectsUnknownTenant() {
        Service service = new Service(null, "Title", "Description", 30, 1);
        when(empresas.tenantExists("acme")).thenReturn(true);

        repository.createService("acme", service);

        ArgumentCaptor<ServiceEntity> captor = ArgumentCaptor.forClass(ServiceEntity.class);
        verify(services).persist(captor.capture());
        assertEquals("acme", captor.getValue().getTenant());
        assertThrows(NotFoundException.class, () -> repository.createService("other", service));
    }

    @Test
    void rejectsOtherTenantsServiceAndInstances() {
        @SuppressWarnings("unchecked")
        PanacheQuery<ServiceEntity> serviceQuery = mock(PanacheQuery.class);
        @SuppressWarnings("unchecked")
        PanacheQuery<ServiceInstanceEntity> instanceQuery = mock(PanacheQuery.class);
        when(services.find("id = ?1 and tenant = ?2", 1L, "other")).thenReturn(serviceQuery);
        when(serviceQuery.firstResultOptional()).thenReturn(Optional.empty());
        when(serviceInstances.find("id = ?1 and service.tenant = ?2", 2L, "other"))
                .thenReturn(instanceQuery);
        when(instanceQuery.firstResultOptional()).thenReturn(Optional.empty());

        assertTrue(repository.getServiceById("other", 1L).isEmpty());
        assertThrows(NotFoundException.class, () -> repository.changeState("other", 1L, false));
        assertTrue(repository.createServiceInstance("other", 1L, 7L, ServiceInstanceState.ACTIVE).isEmpty());
        assertTrue(repository.editServiceInstance("other", 2L, 7L, ServiceInstanceState.ACTIVE).isEmpty());
        assertFalse(repository.deleteServiceInstance("other", 2L));
        verify(serviceInstances, never()).delete(any(ServiceInstanceEntity.class));
    }

    @Test
    void rejectsEmployeeFromAnotherTenant() {
        @SuppressWarnings("unchecked")
        PanacheQuery<ServiceEntity> query = mock(PanacheQuery.class);
        when(services.find("id = ?1 and tenant = ?2", 1L, "acme")).thenReturn(query);
        when(query.firstResultOptional()).thenReturn(Optional.of(new ServiceEntity()));
        when(employees.count("id = ?1 and tenant = ?2", 7L, "acme")).thenReturn(0L);

        assertTrue(repository.createServiceInstance("acme", 1L, 7L, ServiceInstanceState.ACTIVE).isEmpty());
        verify(serviceInstances, never()).persistAndFlush(any(ServiceInstanceEntity.class));
    }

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
