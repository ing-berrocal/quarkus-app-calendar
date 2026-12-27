package com.calendario.app.service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import com.calendario.app.model.ServiceAvailabilityRule;
import com.calendario.app.model.request.ServiceAvailabilityRuleRequest;
import com.calendario.persistence.service.ServiceAvailabilityRuleRepository;
import com.calendario.persistence.service.ServiceRepository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class ServiceAvailabilityRuleManager {

    @Inject
    private ServiceAvailabilityRuleRepository ruleRepository;

    @Inject
    private ServiceRepository serviceRepository;

    private void requireTenantService(String tenant, Long serviceId) {
        if (serviceRepository.getServiceById(tenant, serviceId).isEmpty()) {
            throw new jakarta.ws.rs.NotFoundException("Service not found");
        }
    }

    public List<ServiceAvailabilityRule> findByServiceId(String tenant, Long serviceId) {
        requireTenantService(tenant, serviceId);
        return ruleRepository.findByServiceId(serviceId);
    }

    public ServiceAvailabilityRule create(String tenant, Long serviceId, ServiceAvailabilityRuleRequest request) {
        requireTenantService(tenant, serviceId);
        return ruleRepository.create(tenant, serviceId, request);
    }

    public ServiceAvailabilityRule update(
            String tenant, Long serviceId, Long ruleId, ServiceAvailabilityRuleRequest request) {
        requireTenantService(tenant, serviceId);
        return ruleRepository.update(tenant, serviceId, ruleId, request);
    }

    public void delete(String tenant, Long serviceId, Long ruleId) {
        requireTenantService(tenant, serviceId);
        ruleRepository.delete(tenant, serviceId, ruleId);
    }

    public List<ServiceAvailabilityRule> findByServiceId(Long serviceId) {
        if (serviceRepository.getServiceById(serviceId).isEmpty()) {
            throw new jakarta.ws.rs.NotFoundException("Service not found");
        }
        return ruleRepository.findByServiceId(serviceId);
    }

    public List<ServiceAvailabilityRule> findGlobalRules() {
        return ruleRepository.findGlobalRules();
    }

    public List<ServiceAvailabilityRule> findGlobalRules(String tenant) {
        return ruleRepository.findGlobalRules(tenant);
    }

    public List<ServiceAvailabilityRule> findApplicableRules(Long serviceId, LocalDate date) {
        if (date == null) {
            return List.of();
        }
        return ruleRepository.findApplicableRules(serviceId, date);
    }

    public List<ServiceAvailabilityRule> findApplicableRules(Long serviceId, LocalDate date, String tenant) {
        if (date == null) {
            return List.of();
        }
        return ruleRepository.findApplicableRules(serviceId, date, tenant);
    }

    public ServiceAvailabilityRule create(Long serviceId, ServiceAvailabilityRuleRequest request) {
        return ruleRepository.create(serviceId, request);
    }

    public ServiceAvailabilityRule createGlobal(ServiceAvailabilityRuleRequest request) {
        return ruleRepository.createGlobal(request);
    }

    public ServiceAvailabilityRule createGlobal(String tenant, ServiceAvailabilityRuleRequest request) {
        return ruleRepository.createGlobal(tenant, request);
    }

    public ServiceAvailabilityRule update(
            Long serviceId,
            Long ruleId,
            ServiceAvailabilityRuleRequest request) {
        return ruleRepository.update(serviceId, ruleId, request);
    }

    public ServiceAvailabilityRule updateGlobal(Long ruleId, ServiceAvailabilityRuleRequest request) {
        return ruleRepository.updateGlobal(ruleId, request);
    }

    public ServiceAvailabilityRule updateGlobal(
            String tenant, Long ruleId, ServiceAvailabilityRuleRequest request) {
        return ruleRepository.updateGlobal(tenant, ruleId, request);
    }

    public void delete(Long serviceId, Long ruleId) {
        ruleRepository.delete(serviceId, ruleId);
    }

    public void deleteGlobal(Long ruleId) {
        ruleRepository.deleteGlobal(ruleId);
    }

    public void deleteGlobal(String tenant, Long ruleId) {
        ruleRepository.deleteGlobal(tenant, ruleId);
    }

    public boolean isAvailable(
            Long serviceId,
            LocalDate date,
            LocalTime startTime,
            LocalTime endTime) {
        if (date == null || startTime == null || endTime == null || !endTime.isAfter(startTime)) {
            return false;
        }
        return findApplicableRules(serviceId, date).stream()
                .noneMatch(rule -> rule.blocks(date, startTime, endTime));
    }

    public boolean isAvailable(
            String tenant,
            Long serviceId,
            LocalDate date,
            LocalTime startTime,
            LocalTime endTime) {
        requireTenantService(tenant, serviceId);
        if (date == null || startTime == null || endTime == null || !endTime.isAfter(startTime)) {
            return false;
        }
        return ruleRepository.findApplicableRules(serviceId, date, tenant).stream()
                .noneMatch(rule -> rule.blocks(date, startTime, endTime));
    }

    public boolean isAvailableForServiceInstance(
            LocalDate date,
            LocalTime startTime,
            LocalTime endTime,
            Long serviceInstanceId) {
        return serviceRepository.getServiceIdByServiceInstanceId(serviceInstanceId)
                .map(serviceId -> isAvailable(serviceId, date, startTime, endTime))
                .orElse(false);
    }

    public boolean isAvailableForServiceInstance(
            LocalDate date,
            LocalTime startTime,
            Long serviceInstanceId) {
        Integer duration = serviceRepository.getDurationInMinutesByServiceInstanceId(serviceInstanceId)
                .orElse(null);
        if (duration == null || startTime == null) {
            return false;
        }
        return isAvailableForServiceInstance(
                date,
                startTime,
                startTime.plusMinutes(duration),
                serviceInstanceId);
    }
}
