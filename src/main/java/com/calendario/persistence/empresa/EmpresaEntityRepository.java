package com.calendario.persistence.empresa;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class EmpresaEntityRepository implements PanacheRepository<EmpresaEntity> {
}
