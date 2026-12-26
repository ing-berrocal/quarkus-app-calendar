/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.calendario.app.service;

import jakarta.enterprise.context.ApplicationScoped;

import com.calendario.domain.infrastructure.service.ServiceBeanImplementation;
import com.calendario.domain.model.ServiceInstance;
import com.calendario.app.model.Service;
import com.calendario.app.model.ServiceInstanceState;
import com.calendario.persistence.service.ServiceRepository;
import jakarta.ws.rs.NotFoundException;
import java.util.List;
import java.util.Optional;

/**
 *
 * @author DELL
 */
@ApplicationScoped
public class ServiceManager {

    private final ServiceBeanImplementation serviceBeanImplementation;
    private final ServiceRepository repository;
    
    public ServiceManager(ServiceBeanImplementation serviceBeanImplementation, ServiceRepository repository) {
        this.serviceBeanImplementation = serviceBeanImplementation;
        this.repository = repository;
    }

    public List<Service> findAll(String tenant) {
        return repository.getServices(tenant);
    }

    public Service findById(String tenant, Long id) {
        return repository.getServiceById(tenant, id).orElseThrow(() -> new NotFoundException("Service not found"));
    }

    public List<ServiceInstance> findByServiceId(String tenant, Long id) {
        return repository.getServicesInstanceByServiceId(tenant, id);
    }

    public Service persist(String tenant, Service service) {
        return repository.createService(tenant, service);
    }

    public Service editService(String tenant, Service service) {
        return repository.editServiceDescription(tenant, service);
    }

    public Service changeState(String tenant, Long id, boolean state) {
        return repository.changeState(tenant, id, state);
    }

    public Optional<ServiceInstance> editServiceInstance(
            String tenant, Long id, Long employeeId, ServiceInstanceState state) {
        return repository.editServiceInstance(tenant, id, employeeId, state);
    }

    public Optional<ServiceInstance> addServiceInstance(
            String tenant, Long serviceId, Long employeeId, ServiceInstanceState state) {
        return repository.createServiceInstance(tenant, serviceId, employeeId, state);
    }

    public boolean deleteServiceInstance(String tenant, Long id) {
        return repository.deleteServiceInstance(tenant, id);
    }

    public List<Service> findAll(){
        return serviceBeanImplementation.getServices();
    }
    
    public Service findById(Long id) {
        return serviceBeanImplementation.getService(id);
    }

    public List<ServiceInstance> findByServiceId(Long id) {
        return serviceBeanImplementation.getInstanceService(id);
    }

    public Service persist(Service service) {
        return serviceBeanImplementation.addItem(service);        
    }

    public Service editService(Service service) {
        return serviceBeanImplementation.edit(service);        
    }


    public Service changeState(Long id, boolean state) {
        return serviceBeanImplementation.changeState(id, state);
    }

    public Optional<ServiceInstance> editServiceInstance(Long id, Long employeeId, ServiceInstanceState state) {
        return serviceBeanImplementation.editServiceInstance(id, employeeId, state);
    }

    public Optional<ServiceInstance> addServiceInstance(Long serviceId, Long employeeId, ServiceInstanceState state) {
        return serviceBeanImplementation.addServiceInstance(serviceId, employeeId, state);
    }

    public Optional<ServiceInstance> createServiceInstance(Long serviceId, Long employeeId, ServiceInstanceState state) {
        return addServiceInstance(serviceId, employeeId, state);
    }

    public boolean deleteServiceInstance(Long id) {
        return serviceBeanImplementation.deleteServiceInstance(id);
    }

    public boolean removeServiceInstance(Long id) {
        return deleteServiceInstance(id);
    }
    
}
