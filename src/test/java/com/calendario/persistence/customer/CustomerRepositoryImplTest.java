package com.calendario.persistence.customer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import com.calendario.app.model.Customer;

import org.junit.jupiter.api.Test;

class CustomerRepositoryImplTest {

    @Test
    void mapsTenantFromTerceroEntity() {
        TerceroEntityRepository entities = mock(TerceroEntityRepository.class);
        CustomerRepositoryImpl repository = new CustomerRepositoryImpl();
        repository.terceroEntityRepository = entities;
        TerceroEntity entity = new TerceroEntity();
        entity.setId(7L);
        entity.setTenant("tenant-a");
        when(entities.findByIdOptional(7L)).thenReturn(Optional.of(entity));

        Customer result = repository.findById(7L).orElseThrow();

        assertEquals("tenant-a", result.getTenant());
    }
}
