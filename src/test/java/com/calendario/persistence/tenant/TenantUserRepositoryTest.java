package com.calendario.persistence.tenant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.calendario.app.model.CompanyTenant;

class TenantUserRepositoryTest {
    @Test
    void queriesAndMapsCompaniesByUserId() {
        TenantUserEntityRepository entities = mock(TenantUserEntityRepository.class);
        CompanyTenantEntityRepository companies = mock(CompanyTenantEntityRepository.class);
        CompanyTenantEntity entity = new CompanyTenantEntity();
        entity.tenant = "acme";
        entity.userId = "auth0|123";
        entity.razonSocial = "Acme Ltd";
        when(companies.list("userId", "auth0|123")).thenReturn(List.of(entity));

        List<CompanyTenant> result = new TenantUserRepository(entities, companies)
                .findCompaniesByUserId("auth0|123");

        assertEquals(List.of(new CompanyTenant("acme", "Acme Ltd")), result);
        verify(companies).list("userId", "auth0|123");
    }
}
