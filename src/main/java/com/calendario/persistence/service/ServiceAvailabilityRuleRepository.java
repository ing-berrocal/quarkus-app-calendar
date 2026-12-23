package com.calendario.persistence.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.calendario.app.model.ServiceAvailabilityRule;
import com.calendario.app.model.request.ServiceAvailabilityRuleRequest;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;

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

    public List<ServiceAvailabilityRule> findGlobalRules() {
        return ruleRepository.find("service is null order by id")
                .list()
                .stream()
                .map(this::toModel)
                .toList();
    }

    public List<ServiceAvailabilityRule> findApplicableRules(Long serviceId, LocalDate date) {
        List<ServiceAvailabilityRuleEntity> applicableRules = new ArrayList<>(
                ruleRepository.find(
                        "service is null and (specificDate = ?1 or dayOfWeek = ?2)",
                        date,
                        date.getDayOfWeek())
                        .list());
        if (serviceId != null) {
            applicableRules.addAll(ruleRepository.find(
                    "service.id = ?1 and (specificDate = ?2 or dayOfWeek = ?3)",
                    serviceId,
                    date,
                    date.getDayOfWeek())
                    .list());
        }
        return applicableRules.stream()
                .map(this::toModel)
                .toList();
    }

    @Transactional
    public ServiceAvailabilityRule create(Long serviceId, ServiceAvailabilityRuleRequest request) {
        ServiceEntity service = requireService(serviceId);
        ServiceAvailabilityRuleEntity entity = new ServiceAvailabilityRuleEntity();
        entity.setService(service);
        ensureNoConflicts(toModel(null, serviceId, request), false, null);
        updateFields(entity, request);
        ruleRepository.persistAndFlush(entity);
        return toModel(entity);
    }

    @Transactional
    public ServiceAvailabilityRule createGlobal(ServiceAvailabilityRuleRequest request) {
        ServiceAvailabilityRuleEntity entity = new ServiceAvailabilityRuleEntity();
        ensureNoConflicts(toModel(null, null, request), true, null);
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
        ensureNoConflicts(toModel(ruleId, serviceId, request), false, ruleId);
        updateFields(entity, request);
        ruleRepository.persistAndFlush(entity);
        return toModel(entity);
    }

    @Transactional
    public ServiceAvailabilityRule updateGlobal(
            Long ruleId,
            ServiceAvailabilityRuleRequest request) {
        ServiceAvailabilityRuleEntity entity = findGlobalEntity(ruleId)
                .orElseThrow(() -> new NotFoundException("Global availability rule not found"));
        ensureNoConflicts(toModel(ruleId, null, request), true, ruleId);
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

    @Transactional
    public void deleteGlobal(Long ruleId) {
        ServiceAvailabilityRuleEntity entity = findGlobalEntity(ruleId)
                .orElseThrow(() -> new NotFoundException("Global availability rule not found"));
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

    private Optional<ServiceAvailabilityRuleEntity> findGlobalEntity(Long ruleId) {
        return ruleRepository.find("id = ?1 and service is null", ruleId)
                .firstResultOptional();
    }

    private void ensureNoConflicts(
            ServiceAvailabilityRule candidate,
            boolean globalCandidate,
            Long excludedRuleId) {
        List<ServiceAvailabilityRuleEntity> possibleConflicts = globalCandidate
                ? ruleRepository.listAll()
                : ruleRepository.find("service is null").list();

        boolean hasConflict = possibleConflicts.stream()
                .filter(entity -> !Objects.equals(entity.getId(), excludedRuleId))
                .map(this::toModel)
                .anyMatch(candidate::overlapsApplicability);
        if (hasConflict) {
            throw new WebApplicationException(
                    "An availability rule already applies to this date or weekday",
                    Response.Status.CONFLICT);
        }
    }

    private ServiceAvailabilityRule toModel(
            Long id,
            Long serviceId,
            ServiceAvailabilityRuleRequest request) {
        return new ServiceAvailabilityRule(
                id,
                serviceId,
                request.getRecurrenceType(),
                request.getDate(),
                request.getDayOfWeek(),
                request.getStartTime(),
                request.getEndTime());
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
                entity.getService() == null ? null : entity.getService().getId(),
                entity.getRecurrenceType(),
                entity.getDate(),
                entity.getDayOfWeek(),
                entity.getStartTime(),
                entity.getEndTime());
    }
}
