package com.calendario.app.service;

import java.util.List;
import java.util.Optional;

import com.calendario.app.exception.TenantAlreadyExistsException;
import com.calendario.app.model.Empresa;
import com.calendario.persistence.empresa.EmpresaRepository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;

@ApplicationScoped
public class EmpresaManager {
    private final EmpresaRepository repository;

    public EmpresaManager(EmpresaRepository repository) {
        this.repository = repository;
    }

    public List<Empresa> findAll() {
        return repository.findAll();
    }

    public Optional<Empresa> findById(Long id) {
        return repository.findById(id);
    }

    public Empresa create(Empresa empresa) {
        if (repository.tenantExists(empresa.tenant())) {
            throw new WebApplicationException("Tenant already exists", Response.Status.CONFLICT);
        }
        try {
            return repository.create(empresa);
        } catch (TenantAlreadyExistsException e) {
            throw new WebApplicationException(e, Response.Status.CONFLICT);
        }
    }

    public Optional<Empresa> update(Long id, Empresa empresa) {
        Optional<Empresa> existing = repository.findById(id);
        if (existing.isEmpty()) {
            return Optional.empty();
        }
        if (!existing.get().tenant().equals(empresa.tenant())) {
            throw new WebApplicationException("Tenant cannot be changed", Response.Status.CONFLICT);
        }
        return repository.update(id, empresa);
    }
}
