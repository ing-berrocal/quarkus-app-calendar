package com.calendario.persistence.empresa;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.calendario.app.exception.TenantAlreadyExistsException;
import com.calendario.app.model.Empresa;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import org.hibernate.exception.ConstraintViolationException;

@ApplicationScoped
public class EmpresaRepository {
    private final EmpresaEntityRepository entities;

    public EmpresaRepository(EmpresaEntityRepository entities) {
        this.entities = entities;
    }

    public List<Empresa> findAll() {
        return entities.listAll().stream().map(this::toModel).toList();
    }

    public Optional<Empresa> findById(Long id) {
        return entities.findByIdOptional(id).map(this::toModel);
    }

    public boolean tenantExists(String tenant) {
        return entities.count("tenant", tenant) > 0;
    }

    @Transactional
    public Empresa create(Empresa empresa) {
        EmpresaEntity entity = new EmpresaEntity();
        entity.tenant = empresa.tenant();
        entity.fechaRegistro = LocalDateTime.now();
        applyDetails(entity, empresa);
        try {
            entities.persistAndFlush(entity);
        } catch (ConstraintViolationException e) {
            if ("uq_empresa_tenant".equalsIgnoreCase(e.getConstraintName())) {
                throw new TenantAlreadyExistsException(e);
            }
            throw e;
        }
        return toModel(entity);
    }

    @Transactional
    public Optional<Empresa> update(Long id, Empresa empresa) {
        return entities.findByIdOptional(id).map(entity -> {
            applyDetails(entity, empresa);
            return toModel(entity);
        });
    }

    private void applyDetails(EmpresaEntity entity, Empresa empresa) {
        entity.nit = empresa.nit();
        entity.razonSocial = empresa.razonSocial();
        entity.correoElectronico = empresa.correoElectronico();
    }

    private Empresa toModel(EmpresaEntity entity) {
        return new Empresa(entity.id, entity.tenant, entity.nit, entity.razonSocial,
                entity.correoElectronico, entity.fechaRegistro);
    }
}
