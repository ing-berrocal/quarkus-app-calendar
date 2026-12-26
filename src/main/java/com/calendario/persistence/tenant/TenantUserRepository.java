package com.calendario.persistence.tenant;

import java.util.List;
import java.util.Optional;

import com.calendario.app.model.CompanyTenant;
import com.calendario.app.model.TenantUser;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class TenantUserRepository {
    private final TenantUserEntityRepository entities;
    private final CompanyTenantEntityRepository companies;

    public TenantUserRepository(TenantUserEntityRepository entities, CompanyTenantEntityRepository companies) {
        this.entities = entities;
        this.companies = companies;
    }

    public List<TenantUser> findAll() {
        return entities.listAll().stream().map(this::toModel).toList();
    }

    public List<TenantUser> findByTenant(String tenant) {
        return entities.list("tenant", tenant).stream().map(this::toModel).toList();
    }

    public List<CompanyTenant> findCompaniesByUserId(String userId) {
        return companies.list("userId", userId).stream()
                .map(company -> new CompanyTenant(company.tenant, company.razonSocial))
                .toList();
    }

    public Optional<TenantUser> findById(String tenant, String userId) {
        return entities.findByIdOptional(new TenantUserId(tenant, userId)).map(this::toModel);
    }

    public boolean exists(String tenant, String userId) {
        return entities.count("tenant = ?1 and userId = ?2", tenant, userId) > 0;
    }

    @Transactional
    public TenantUser create(TenantUser membership) {
        TenantUserEntity entity = new TenantUserEntity();
        entity.tenant = membership.tenant();
        entity.userId = membership.userId();
        entity.email = membership.email();
        entities.persistAndFlush(entity);
        return toModel(entity);
    }

    @Transactional
    public Optional<TenantUser> update(String tenant, String userId, TenantUser membership) {
        TenantUserId id = new TenantUserId(tenant, userId);
        return entities.findByIdOptional(id).map(entity -> {
            entity.email = membership.email();
            return toModel(entity);
        });
    }

    @Transactional
    public boolean delete(String tenant, String userId) {
        return entities.delete("tenant = ?1 and userId = ?2", tenant, userId) > 0;
    }

    private TenantUser toModel(TenantUserEntity entity) {
        return new TenantUser(entity.tenant, entity.userId, entity.email);
    }
}
