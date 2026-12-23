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
import java.util.List;
import java.util.Optional;

/**
 *
 * @author DELL
 */
@ApplicationScoped
public class ServiceManager {

    private final ServiceBeanImplementation serviceBeanImplementation;
    
    public ServiceManager(ServiceBeanImplementation serviceBeanImplementation) {
        this.serviceBeanImplementation = serviceBeanImplementation;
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
