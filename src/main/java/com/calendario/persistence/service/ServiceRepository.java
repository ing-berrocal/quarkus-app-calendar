/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.calendario.persistence.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import com.calendario.app.model.Service;
import com.calendario.app.model.ServiceInstanceState;
import com.calendario.domain.model.ServiceInstance;
import com.calendario.persistence.employee.EmployeeRepository;
import com.calendario.persistence.empresa.EmpresaRepository;
import jakarta.ws.rs.NotFoundException;


@ApplicationScoped
public class ServiceRepository  {
        
    @Inject
    private ServiceEntityRepository serviceRepository; 

    @Inject
    private ServiceInstanceEntityRepository serviceInstanceRepository; 

    @Inject
    private EmployeeRepository employeeRepository;

    @Inject
    private EmpresaRepository empresaRepository;

    public Optional<Service> getServiceById(Long id){
        return serviceRepository.findByIdOptional(id)
                .map(this::toModel);                
    }

    public Optional<Service> getServiceById(String tenant, Long id) {
        return findService(tenant, id).map(this::toModel);
    }

    private Optional<ServiceEntity> findService(String tenant, Long id) {
        return serviceRepository.find("id = ?1 and tenant = ?2", id, tenant).firstResultOptional();
    }

    private Optional<ServiceInstanceEntity> findInstance(String tenant, Long id) {
        return serviceInstanceRepository.find("id = ?1 and service.tenant = ?2", id, tenant)
                .firstResultOptional();
    }

    public List<Service> getServices(String tenant) {
        return serviceRepository.list("tenant", tenant).stream().map(this::toModel).toList();
    }

    public List<ServiceInstance> getServicesInstanceByServiceId(String tenant, Long id) {
        if (findService(tenant, id).isEmpty()) {
            throw new NotFoundException("Service not found");
        }
        return getServicesInstanceByServiceId(id);
    }

    @Transactional
    public Service createService(String tenant, Service service) {
        if (!empresaRepository.tenantExists(tenant)) {
            throw new NotFoundException("Tenant not found");
        }
        return createServiceWithTenant(tenant, service);
    }

    @Transactional
    public Service editServiceDescription(String tenant, Service service) {
        ServiceEntity entity = findService(tenant, service.serviceId())
                .orElseThrow(() -> new NotFoundException("Service not found"));
        entity.setDescription(service.description());
        entity.setTitle(service.title());
        if (service.code() != null) {
            entity.setCode(service.code());
        }
        serviceRepository.persistAndFlush(entity);
        return toModel(entity);
    }

    @Transactional
    public Service changeState(String tenant, Long id, boolean state) {
        ServiceEntity entity = findService(tenant, id)
                .orElseThrow(() -> new NotFoundException("Service not found"));
        entity.setState(state);
        return toModel(entity);
    }

    @Transactional
    public Optional<ServiceInstance> createServiceInstance(
            String tenant, Long serviceId, Long employeeId, ServiceInstanceState state) {
        if (findService(tenant, serviceId).isEmpty() || !employeeBelongsToTenant(tenant, employeeId)) {
            return Optional.empty();
        }
        return createServiceInstance(serviceId, employeeId, state);
    }

    @Transactional
    public Optional<ServiceInstance> editServiceInstance(
            String tenant, Long id, Long employeeId, ServiceInstanceState state) {
        if (findInstance(tenant, id).isEmpty() || !employeeBelongsToTenant(tenant, employeeId)) {
            return Optional.empty();
        }
        return editServiceInstance(id, employeeId, state);
    }

    @Transactional
    public boolean deleteServiceInstance(String tenant, Long id) {
        return findInstance(tenant, id).isPresent() && deleteServiceInstance(id);
    }

    private boolean employeeBelongsToTenant(String tenant, Long employeeId) {
        return employeeId != null && employeeRepository.count("id = ?1 and tenant = ?2", employeeId, tenant) > 0;
    }
    
    public List<ServiceInstance> getServicesInstanceByServiceId(Long id){
        return serviceRepository.findByIdOptional(id)
                .map(e->e.getViewServiceInstance())
                .map(e->
                        e.stream().map(f->new ServiceInstance(
                                f.getId(), f.getEmployeeName(), f.getState(), f.getEmployeeId()))
                        .collect(Collectors.toList())
                ).orElse(Collections.EMPTY_LIST);                
    }

    public Optional<ServiceInstance> getServiceInstanceById(Long id){
        return serviceInstanceRepository.findByIdOptional(id)
                .map(f -> new ServiceInstance(
                        f.getId(),
                        f.getEmployee() == null ? null : f.getEmployee().getFullName(),
                        f.getState(),
                        f.getEmployee() == null ? null : f.getEmployee().getId()));
    }

    public Optional<Integer> getDurationInMinutesByServiceInstanceId(Long id) {
        return serviceInstanceRepository.findByIdOptional(id)
                .map(ServiceInstanceEntity::getService)
                .map(ServiceEntity::getDurationInMinute);
    }

    @Transactional
    public Optional<ServiceInstance> createServiceInstance(
            Long serviceId, Long employeeId, ServiceInstanceState state) {
        var service = serviceRepository.findByIdOptional(serviceId);
        if (service.isEmpty()) {
            return Optional.empty();
        }

        var employee = employeeRepository.findByIdOptional(employeeId);
        if (employee.isEmpty()) {
            return Optional.empty();
        }

        ServiceInstanceEntity entity = new ServiceInstanceEntity();
        entity.setService(service.get());
        entity.setEmployee(employee.get());
        entity.setState(state == null ? ServiceInstanceState.ACTIVE : state);
        serviceInstanceRepository.persistAndFlush(entity);

        ServiceEntity serviceEntity = service.get();
        Integer concurrency = serviceEntity.getServiceConcurrency();
        serviceEntity.setServiceConcurrency(concurrency == null ? 1 : concurrency + 1);
        serviceRepository.persistAndFlush(serviceEntity);

        return Optional.of(new ServiceInstance(
                entity.getId(),
                employee.get().getFullName(),
                entity.getState(),
                employee.get().getId()));
    }

    public Optional<ServiceInstance> addServiceInstance(
            Long serviceId, Long employeeId, ServiceInstanceState state) {
        return createServiceInstance(serviceId, employeeId, state);
    }

    @Transactional
    public boolean deleteServiceInstance(Long id) {
        var instance = serviceInstanceRepository.findByIdOptional(id);
        if (instance.isEmpty()) {
            return false;
        }

        ServiceEntity serviceEntity = instance.get().getService();
        serviceInstanceRepository.delete(instance.get());

        if (serviceEntity != null) {
            Integer concurrency = serviceEntity.getServiceConcurrency();
            serviceEntity.setServiceConcurrency(concurrency == null
                    ? 0
                    : Math.max(0, concurrency - 1));
            serviceRepository.persistAndFlush(serviceEntity);
        }

        return true;
    }

    public boolean removeServiceInstance(Long id) {
        return deleteServiceInstance(id);
    }

    public Optional<Long> getServiceIdByServiceInstanceId(Long id) {
        return serviceInstanceRepository.findByIdOptional(id)
                .map(ServiceInstanceEntity::getService)
                .map(ServiceEntity::getId);
    }
  
    @Transactional
    public Optional<ServiceInstance> editServiceInstance(Long id, Long employeeId, ServiceInstanceState state) {
        var instance = serviceInstanceRepository.findByIdOptional(id);
        if (instance.isEmpty()) {
            return Optional.empty();
        }

        var employee = employeeRepository.findByIdOptional(employeeId);
        if (employee.isEmpty()) {
            return Optional.empty();
        }

        ServiceInstanceEntity entity = instance.get();
        entity.setEmployee(employee.get());
        entity.setState(state);
        serviceInstanceRepository.persistAndFlush(entity);

        return Optional.of(new ServiceInstance(
                entity.getId(),
                employee.get().getFullName(),
                entity.getState(),
                employee.get().getId()));
    }
    
    @Transactional 
    public Service createService(Service serviceModel) {
        return createServiceWithTenant(null, serviceModel);
    }

    private Service createServiceWithTenant(String tenant, Service serviceModel) {
        ServiceEntity serviceEntity = new ServiceEntity();
        serviceEntity.setTenant(tenant);
        serviceEntity.setCode(serviceModel.code());
        serviceEntity.setTitle(serviceModel.title());
        serviceEntity.setDescription(serviceModel.description());
        serviceEntity.setDurationInMinute(serviceModel.durationInMinute());
        serviceEntity.setServiceConcurrency(serviceModel.serviceConcurrency());
        serviceEntity.setState(Boolean.TRUE);
        
        var list = new ArrayList<ServiceInstanceEntity>();
        for(int i=0;i<serviceModel.serviceConcurrency();i++){
            var si = new ServiceInstanceEntity();
            si.setService(serviceEntity);
            si.setState(ServiceInstanceState.ACTIVE);
            list.add(si);
        }
        
        serviceEntity.setServiceInstance(list);
        
        serviceRepository.persist(serviceEntity);
        
        return toModel(serviceEntity);
    }

    public List<Service> getServices() {
        return serviceRepository.findAll()
                .stream()
                .map(this::toModel)
                .collect(Collectors.toList()); 
    }

    @Transactional
    public Service editServiceDescription(Service service) {
        // TODO Auto-generated method stub
        ServiceEntity byId = serviceRepository.findById(service.serviceId());

        byId.setDescription(service.description());
        byId.setTitle(service.title());
        if (service.code() != null) {
            byId.setCode(service.code());
        }
        serviceRepository.persistAndFlush(byId);
        serviceRepository.getEntityManager().detach(byId);

        return new Service(null,null, null, 0, 0);

    }

    @Transactional
    public Optional<Service> changeState(Long id, boolean state) {
        return serviceRepository.findByIdOptional(id).map(e -> {
            e.setState(state);
            return toModel(e);
        });
    }

    private Service toModel(ServiceEntity e) {
        return new Service(e.getId(),
                e.getCode(),
                e.getTitle(),
                e.getDescription(),
                e.getDurationInMinute(),
                e.getServiceConcurrency(),
                e.getState());
    }
}
