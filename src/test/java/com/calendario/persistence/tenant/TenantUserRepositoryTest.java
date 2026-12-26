package com.calendario.persistence.tenant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.calendario.app.model.TenantUser;

class TenantUserRepositoryTest {
    @Test
    void queriesAndMapsMembershipsByUserId() {
        TenantUserEntityRepository entities = mock(TenantUserEntityRepository.class);
        TenantUserEntity entity = new TenantUserEntity();
        entity.tenant = "acme";
        entity.userId = "auth0|123";
        entity.email = "user@example.com";
        when(entities.list("userId", "auth0|123")).thenReturn(List.of(entity));

        List<TenantUser> result = new TenantUserRepository(entities).findByUserId("auth0|123");

        assertEquals(List.of(new TenantUser("acme", "auth0|123", "user@example.com")), result);
        verify(entities).list("userId", "auth0|123");
    }
}
