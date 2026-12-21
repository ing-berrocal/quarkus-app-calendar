package com.calendario.persistence.service;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class ServiceAvailabilityRuleEntityRepository
        implements PanacheRepository<ServiceAvailabilityRuleEntity> {
}
