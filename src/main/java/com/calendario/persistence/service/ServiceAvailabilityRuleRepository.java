package com.calendario.persistence.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import com.calendario.app.model.ServiceAvailabilityRule;
import com.calendario.app.model.request.ServiceAvailabilityRuleRequest;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.NotFoundException;

@ApplicationScoped
public class ServiceAvailabilityRuleRepository {

    @Inject
    private ServiceAvailabilityRuleEntityRepository ruleRepository;

    @Inject
    private ServiceEntityRepository serviceRepository;

    public List<ServiceAvailabilityRule> findByServiceId(Long serviceId) {
        return ruleRepository.find("service.id = ?1 order by id", serviceId)
                .list()
                .stream()
                .map(this::toModel)
                .toList();
    }

    public List<ServiceAvailabilityRule> findApplicableRules(Long serviceId, LocalDate date) {
        return ruleRepository.find(
                "service.id = ?1 and (specificDate = ?2 or dayOfWeek = ?3)",
                serviceId,
                date,
                date.getDayOfWeek())
                .list()
                .stream()
                .map(this::toModel)
                .toList();
    }

    @Transactional
    public ServiceAvailabilityRule create(Long serviceId, ServiceAvailabilityRuleRequest request) {
        ServiceEntity service = requireService(serviceId);
        ServiceAvailabilityRuleEntity entity = new ServiceAvailabilityRuleEntity();
        entity.setService(service);
        updateFields(entity, request);
        ruleRepository.persistAndFlush(entity);
        return toModel(entity);
    }

    @Transactional
    public ServiceAvailabilityRule update(
            Long serviceId,
            Long ruleId,
            ServiceAvailabilityRuleRequest request) {
        requireService(serviceId);
        ServiceAvailabilityRuleEntity entity = findEntity(serviceId, ruleId)
                .orElseThrow(() -> new NotFoundException("Availability rule not found"));
        updateFields(entity, request);
        ruleRepository.persistAndFlush(entity);
        return toModel(entity);
    }

    @Transactional
    public void delete(Long serviceId, Long ruleId) {
        requireService(serviceId);
        ServiceAvailabilityRuleEntity entity = findEntity(serviceId, ruleId)
                .orElseThrow(() -> new NotFoundException("Availability rule not found"));
        ruleRepository.delete(entity);
    }

    private ServiceEntity requireService(Long serviceId) {
        return serviceRepository.findByIdOptional(serviceId)
                .orElseThrow(() -> new NotFoundException("Service not found"));
    }

    private Optional<ServiceAvailabilityRuleEntity> findEntity(Long serviceId, Long ruleId) {
        return ruleRepository.find("id = ?1 and service.id = ?2", ruleId, serviceId)
                .firstResultOptional();
    }

    private void updateFields(
            ServiceAvailabilityRuleEntity entity,
            ServiceAvailabilityRuleRequest request) {
        entity.setRecurrenceType(request.getRecurrenceType());
        entity.setDate(request.getDate());
        entity.setDayOfWeek(request.getDayOfWeek());
        entity.setStartTime(request.getStartTime());
        entity.setEndTime(request.getEndTime());
    }

    private ServiceAvailabilityRule toModel(ServiceAvailabilityRuleEntity entity) {
        return new ServiceAvailabilityRule(
                entity.getId(),
                entity.getService().getId(),
                entity.getRecurrenceType(),
                entity.getDate(),
                entity.getDayOfWeek(),
                entity.getStartTime(),
                entity.getEndTime());
    }
}
