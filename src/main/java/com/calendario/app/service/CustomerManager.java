package com.calendario.app.service;

import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.calendario.app.exception.AppointmentException;
import com.calendario.app.model.Customer;
import com.calendario.persistence.customer.CustomerRepositoryImpl;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class CustomerManager {
    
    private Logger logger = LoggerFactory.getLogger(getClass());

    @Inject
    CustomerRepositoryImpl customerRepository;

    public long getCount() {
        return customerRepository.getCount();
    }

    public List<Customer> getCustomers() {
        return customerRepository.findAll();
    }

    public List<Customer> getCustomers(String tenant) {
        return customerRepository.findAll(tenant);
    }

    public Optional<Customer> getCustomerByDocumentNumber(String documentNumber) {
        return customerRepository.findByDocumentNumber(documentNumber);
    }

    public Optional<Customer> getCustomerByDocumentNumber(String documentNumber, String tenant) {
        return customerRepository.findByDocumentNumber(documentNumber, tenant);
    }

    public List<Customer> searchCustomer(String text) {
        return customerRepository.findByText(text);
    }

    public List<Customer> searchCustomer(String text, String tenant) {
        return customerRepository.findByText(text, tenant);
    }

    public Optional<Customer> getCustomerById(Long id) {
        return customerRepository.findById(id);
    }

    public Optional<Customer> getCustomerById(Long id, String tenant) {
        return customerRepository.findById(id, tenant);
    }

    @Transactional
    public void addCustomer(Customer customer) {

        logger.info("Adding customer {}", customer);

        if (customerRepository.findByEmail(customer.getEmail()).isPresent()) {
            throw new AppointmentException("Email already exists");
        }

        if (customerRepository.findByDocumentNumber(customer.getDocumentNumber()).isPresent()) {
            throw new AppointmentException("Document Number already exists");
        }

        customerRepository.save(customer);
    }

    @Transactional
    public void updateTercero(Long id, Customer tercero) {

        Optional<Customer> existingTerceroOpt = tercero.getTenant() == null
                ? customerRepository.findById(id)
                : customerRepository.findById(id, tercero.getTenant());
        
        if (existingTerceroOpt.isEmpty()) {
            throw new AppointmentException("Tercero not found");
        }

        Customer existingTercero = existingTerceroOpt.get();

        if (tercero.getTenant() != null && !tercero.getTenant().equals(existingTercero.getTenant())) {
            throw new AppointmentException("Customer doesn't belong to tenant");
        }

        if (!existingTercero.getDocumentNumber().equals(tercero.getDocumentNumber()) && customerRepository.findByDocumentNumber(tercero.getDocumentNumber()).isPresent()) {
            throw new AppointmentException("Document Number already exists");
        }
        
        tercero.setId(id);
        tercero.setEmail(existingTercero.getEmail());
        if (tercero.getTenant() == null) {
            tercero.setTenant(existingTercero.getTenant());
        }
        //existingTercero.setFullname(tercero.getFullname());
        //existingTercero.setNames(tercero.getNames());
        //existingTercero.setDocumentNumber(tercero.getDocumentNumber());
        //existingTercero.setTelephone(tercero.getTelephone());
        //existingTercero.setAddress(tercero.getAddress());
        //existingTercero.setEmail(tercero.getEmail());
        //existingTercero.setState(tercero.getState());
        customerRepository.updateSave(tercero);
    }

    @Transactional
    public void deleteTercero(Long id) {
        customerRepository.deleteById(id);
    }
}
