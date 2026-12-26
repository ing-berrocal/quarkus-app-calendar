
package com.calendario.domain.infrastructure.service;

import com.calendario.persistence.service.ServiceRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.List;

import com.calendario.app.interceptor.Logged;
import com.calendario.app.model.Service;
import com.calendario.app.model.ServiceInstanceState;
import com.calendario.domain.model.ServiceInstance;
import java.util.Optional;

/**
 *
 * @author DELL
 */
@Logged
@ApplicationScoped
public class ServiceBeanImplementation {

    @Inject
    private ServiceRepository serviceRepository;
    
    public List<Service> getServices() {    
        return serviceRepository.getServices();
    }
    
    public Service getService(Long serviceId) {    
        return serviceRepository.getServiceById(serviceId).orElseThrow(() -> new RuntimeException("Service not found"));
    }

    public Service getService(String tenant, Long serviceId) {
        return serviceRepository.getServiceById(tenant, serviceId)
                .orElseThrow(() -> new RuntimeException("Service not found"));
    }

    public List<ServiceInstance> getInstanceService(Long serviceId) {
        return serviceRepository.getServicesInstanceByServiceId(serviceId);
    }

    public List<ServiceInstance> getInstanceService(String tenant, Long serviceId) {
        return serviceRepository.getServicesInstanceByServiceId(tenant, serviceId);
    }

    public Service addItem(Service service) {
        return serviceRepository.createService(service);
    }

    public Service edit(Service service) {
        return serviceRepository.editServiceDescription(service);
    }

    public Service changeState(Long id, boolean state) {
        return serviceRepository.changeState(id, state)
                .orElseThrow(() -> new RuntimeException("Service not found"));
    }

    public Optional<ServiceInstance> editServiceInstance(Long id, Long employeeId, ServiceInstanceState state) {
        return serviceRepository.editServiceInstance(id, employeeId, state);
    }

    public Optional<ServiceInstance> addServiceInstance(Long serviceId, Long employeeId, ServiceInstanceState state) {
        return serviceRepository.createServiceInstance(serviceId, employeeId, state);
    }

    public Optional<ServiceInstance> createServiceInstance(Long serviceId, Long employeeId, ServiceInstanceState state) {
        return addServiceInstance(serviceId, employeeId, state);
    }

    public boolean deleteServiceInstance(Long id) {
        return serviceRepository.deleteServiceInstance(id);
    }

    public boolean removeServiceInstance(Long id) {
        return deleteServiceInstance(id);
    }
    
}
