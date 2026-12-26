package com.calendario.app.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import com.calendario.app.model.Employee;
import com.calendario.persistence.employee.EmployeeEntity;
import com.calendario.persistence.employee.EmployeeRepository;
import com.calendario.persistence.empresa.EmpresaRepository;

import io.quarkus.hibernate.orm.panache.PanacheQuery;
import io.quarkus.test.InjectMock;
import io.quarkus.test.component.QuarkusComponentTest;
import jakarta.inject.Inject;
import jakarta.ws.rs.NotFoundException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

@QuarkusComponentTest
class EmployeeResourceTest {
    @Inject
    EmployeeResource resource;

    @InjectMock
    EmployeeRepository employees;

    @InjectMock
    EmpresaRepository empresas;

    @Test
    void listUsesRequestedTenant() {
        EmployeeEntity entity = new EmployeeEntity();
        entity.setId(1L);
        entity.setFullName("John Doe");
        when(employees.list("tenant", "acme")).thenReturn(List.of(entity));

        assertEquals(List.of(new Employee(1L, "John Doe")), resource.listEmployees("acme"));
        verify(employees).list("tenant", "acme");
        verify(employees, never()).listAll();
    }

    @Test
    void updatesOnlyAnEmployeeOfRequestedTenant() {
        @SuppressWarnings("unchecked")
        PanacheQuery<EmployeeEntity> ownQuery = mock(PanacheQuery.class);
        @SuppressWarnings("unchecked")
        PanacheQuery<EmployeeEntity> otherQuery = mock(PanacheQuery.class);
        EmployeeEntity entity = new EmployeeEntity();
        entity.setFullName("Original Name");
        when(employees.find("id = ?1 and tenant = ?2", 1L, "acme")).thenReturn(ownQuery);
        when(employees.find("id = ?1 and tenant = ?2", 1L, "other")).thenReturn(otherQuery);
        when(ownQuery.firstResult()).thenReturn(entity);
        when(otherQuery.firstResult()).thenReturn(null);

        assertFalse(resource.updateEmployeeName("other", 1L, "Wrong Tenant"));
        assertEquals("Original Name", entity.getFullName());
        assertTrue(resource.updateEmployeeName("acme", 1L, "New Name"));
        assertEquals("New Name", entity.getFullName());
    }

    @Test
    void createsEmployeeOnlyForExistingTenant() {
        when(empresas.tenantExists("acme")).thenReturn(true);
        Employee employee = new Employee(null, "John Doe");

        resource.addEmployee("acme", employee);

        ArgumentCaptor<EmployeeEntity> captor = ArgumentCaptor.forClass(EmployeeEntity.class);
        verify(employees).persist(captor.capture());
        assertEquals("acme", captor.getValue().getTenant());
        assertEquals("John Doe", captor.getValue().getFullName());
        assertTrue(captor.getValue().getState());
    }

    @Test
    void rejectsCreationForUnknownTenant() {
        assertThrows(NotFoundException.class, () -> resource.addEmployee("unknown", new Employee(null, "John Doe")));
        verify(employees, never()).persist(any(EmployeeEntity.class));
    }
}
