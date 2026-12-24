package com.calendario.app.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import com.calendario.app.exception.TenantAlreadyExistsException;
import com.calendario.app.model.Empresa;
import com.calendario.persistence.empresa.EmpresaRepository;
import jakarta.ws.rs.WebApplicationException;
import org.junit.jupiter.api.Test;

class EmpresaManagerTest {
    private final EmpresaRepository repository = mock(EmpresaRepository.class);
    private final EmpresaManager manager = new EmpresaManager(repository);
    private final Empresa empresa = new Empresa(1L, "acme", "123", "Acme",
            "info@example.com", LocalDateTime.of(2026, 1, 1, 10, 0));

    @Test
    void rejectsExistingTenant() {
        when(repository.tenantExists("acme")).thenReturn(true);
        WebApplicationException error = assertThrows(WebApplicationException.class, () -> manager.create(empresa));
        assertEquals(409, error.getResponse().getStatus());
    }

    @Test
    void rejectsTenantCreatedConcurrently() {
        when(repository.create(empresa)).thenThrow(new TenantAlreadyExistsException(new RuntimeException()));
        WebApplicationException error = assertThrows(WebApplicationException.class, () -> manager.create(empresa));
        assertEquals(409, error.getResponse().getStatus());
    }

    @Test
    void rejectsChangingTenantAndReportsMissingCompany() {
        when(repository.findById(1L)).thenReturn(Optional.of(empresa));
        Empresa changed = new Empresa(null, "other", "123", "Acme", "info@example.com", null);
        WebApplicationException error = assertThrows(WebApplicationException.class, () -> manager.update(1L, changed));
        assertEquals(409, error.getResponse().getStatus());
        when(repository.findById(2L)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), manager.update(2L, changed));
    }
}
