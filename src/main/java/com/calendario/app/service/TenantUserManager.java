package com.calendario.app.service;

import java.util.List;
import java.util.Optional;

import com.calendario.app.model.CompanyTenant;
import com.calendario.app.model.TenantUser;
import com.calendario.persistence.empresa.EmpresaRepository;
import com.calendario.persistence.tenant.TenantUserRepository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;

@ApplicationScoped
public class TenantUserManager {
    private final TenantUserRepository repository;
    private final EmpresaRepository empresaRepository;

    public TenantUserManager(TenantUserRepository repository, EmpresaRepository empresaRepository) {
        this.repository = repository;
        this.empresaRepository = empresaRepository;
    }

    public List<TenantUser> findAll() {
        return repository.findAll();
    }

    public List<TenantUser> findByTenant(String tenant) {
        return repository.findByTenant(tenant);
    }

    public List<CompanyTenant> findCompaniesByUserId(String userId) {
        return repository.findCompaniesByUserId(userId);
    }

    public Optional<TenantUser> findById(String tenant, String userId) {
        return repository.findById(tenant, userId);
    }

    public TenantUser create(TenantUser membership) {
        if (!empresaRepository.tenantExists(membership.tenant())) {
            throw new WebApplicationException("Tenant not found", Response.Status.NOT_FOUND);
        }
        if (repository.exists(membership.tenant(), membership.userId())) {
            throw new WebApplicationException("Tenant user already exists", Response.Status.CONFLICT);
        }
        return repository.create(membership);
    }

    public Optional<TenantUser> update(String tenant, String userId, TenantUser membership) {
        if (!repository.findById(tenant, userId).isPresent()) {
            return Optional.empty();
        }
        return repository.update(tenant, userId,
                new TenantUser(tenant, userId, membership.email()));
    }

    public boolean delete(String tenant, String userId) {
        return repository.delete(tenant, userId);
    }
}
