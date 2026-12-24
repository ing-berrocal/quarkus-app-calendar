package com.calendario.persistence.empresa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.sql.SQLException;
import java.util.Optional;

import com.calendario.app.exception.TenantAlreadyExistsException;
import com.calendario.app.model.Empresa;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;

class EmpresaRepositoryTest {
    private final EmpresaEntityRepository entities = mock(EmpresaEntityRepository.class);
    private final EmpresaRepository repository = new EmpresaRepository(entities);

    @Test
    void createsAndUpdatesWithoutChangingTenantOrRegistrationDate() {
        doAnswer(invocation -> {
            EmpresaEntity entity = invocation.getArgument(0);
            entity.id = 1L;
            return null;
        }).when(entities).persistAndFlush(any(EmpresaEntity.class));
        Empresa created = repository.create(new Empresa(null, "acme", "123", "Acme",
                "info@example.com", null));
        assertEquals("acme", created.tenant());
        assertEquals(1L, created.id());
        assertNotNull(created.fechaRegistro());

        EmpresaEntity entity = new EmpresaEntity();
        entity.id = 1L;
        entity.tenant = "acme";
        entity.fechaRegistro = LocalDateTime.of(2025, 1, 1, 12, 0);
        when(entities.findByIdOptional(1L)).thenReturn(Optional.of(entity));
        Empresa updated = repository.update(1L, new Empresa(null, "acme", "456", "New",
                "new@example.com", null)).orElseThrow();
        assertEquals("456", updated.nit());
        assertEquals("New", updated.razonSocial());
        assertEquals("new@example.com", updated.correoElectronico());
        assertEquals("acme", updated.tenant());
        assertEquals(entity.fechaRegistro, updated.fechaRegistro());
    }

    @Test
    void translatesOnlyTenantUniquenessViolation() {
        Empresa empresa = new Empresa(null, "acme", "123", "Acme", "info@example.com", null);
        ConstraintViolationException duplicate = new ConstraintViolationException(
                "duplicate", new SQLException(), "uq_empresa_tenant");
        doThrow(duplicate).when(entities).persistAndFlush(any(EmpresaEntity.class));
        assertThrows(TenantAlreadyExistsException.class, () -> repository.create(empresa));

        ConstraintViolationException other = new ConstraintViolationException(
                "other", new SQLException(), "other_constraint");
        doThrow(other).when(entities).persistAndFlush(any(EmpresaEntity.class));
        assertSame(other, assertThrows(ConstraintViolationException.class, () -> repository.create(empresa)));
    }
}
