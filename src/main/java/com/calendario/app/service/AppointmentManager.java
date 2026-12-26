package com.calendario.app.service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.calendario.app.exception.AppointmentException;
import com.calendario.app.interceptor.Logged;
import com.calendario.app.model.Appointment;
import com.calendario.app.model.AppointmentStatus;
import com.calendario.app.model.AppointmentView;
import com.calendario.app.model.Customer;
import com.calendario.app.model.Service;
import com.calendario.persistence.appointment.AppointmentRepository;
import com.calendario.persistence.customer.CustomerRepositoryImpl;
import com.calendario.persistence.employee.EmployeeRepository;
import com.calendario.persistence.service.ServiceRepository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@Logged
@ApplicationScoped
public class AppointmentManager {

    @Inject
    private CustomerRepositoryImpl customerRepositoryImpl;

    @Inject
    private ServiceRepository serviceRepository;

    @Inject
    private AppointmentRepository appointmentRepository;

    @Inject
    private ServiceAvailabilityRuleManager availabilityRuleManager;

    @Inject
    private EmployeeRepository employeeRepository;

    public List<AppointmentView> getAppointment(LocalDate queryDate,Optional<Long> serviceId){

        return appointmentRepository.getAppointmentList(queryDate, serviceId);
    }

    public List<AppointmentView> getAppointment(LocalDate queryDate, Optional<Long> serviceId, String tenant) {
        return appointmentRepository.getAppointmentList(queryDate, serviceId, tenant);
    }
    
    public List<AppointmentView> getRangeAppointment(LocalDate initDate, LocalDate endDate) {
        
        return appointmentRepository.getAppointmentList(initDate, endDate);
    }

    public List<AppointmentView> getRangeAppointment(LocalDate initDate, LocalDate endDate, String tenant) {
        return appointmentRepository.getAppointmentList(initDate, endDate, tenant);
    }

    public Appointment createAppointment(Appointment appointment) {

        appointment = validateAndComplete(appointment);
        if(Objects.nonNull(appointment.customerId())){
            Customer customer = validateCustomer(appointment.customerId(), appointment.tenant());
            
            if (appointment.serviceId() != null) {
                boolean hasActiveAppointment = appointment.tenant() == null
                        ? appointmentRepository.hasActiveAppointmentForService(
                                appointment.customerId(), appointment.serviceId())
                        : appointmentRepository.hasActiveAppointmentForService(
                                appointment.customerId(), appointment.serviceId(), appointment.tenant());
                if (hasActiveAppointment) {
                    throw new AppointmentException("Customer already has an active appointment for this service");
                }
            }
        }

        validateAvailability(appointment);
        return appointmentRepository.addAppointment(appointment);
    }

    public Appointment updateAppointment(Appointment appointment) {
        if (Objects.isNull(appointment.id())) {
            throw new AppointmentException("Appointment ID is required");
        }
        Appointment updatedAppointment = validateAndComplete(appointment);
        validateAvailability(updatedAppointment);
        return appointmentRepository.editAppointment(updatedAppointment);
    }

    public Appointment updateAppoimentStatus(Appointment appointment, String status, String note) {
        if (Objects.isNull(appointment.id())) {
            throw new AppointmentException("Appointment ID is required");
        }

        AppointmentStatus newStatus;
        try {
            newStatus = AppointmentStatus.fromValue(status == null ? null : status.trim());
        } catch (IllegalArgumentException e) {
            throw new AppointmentException("Invalid appointment status");
        }

        if (Objects.isNull(note) || note.isBlank()) {
            throw new AppointmentException("Appointment status note is required");
        }

        return appointment.tenant() == null
                ? appointmentRepository.editStatus(appointment.id(), newStatus, note.trim())
                : appointmentRepository.editStatus(appointment.id(), newStatus, note.trim(), appointment.tenant());
    }

    private Appointment validateAndComplete(Appointment appointment) {
        validateAppointmentDate(appointment.date());
        if (appointment.startTime() == null) {
            throw new AppointmentException("Appointment start time is required");
        }
        if (appointment.endTime() != null && !appointment.endTime().isAfter(appointment.startTime())) {
            throw new AppointmentException("Appointment end time must be after start time");
        }
        Service service = appointment.serviceId() == null ? null
                : (appointment.tenant() == null
                        ? serviceRepository.getServiceById(appointment.serviceId())
                        : serviceRepository.getServiceById(appointment.tenant(), appointment.serviceId()))
                        .orElseThrow(() -> new AppointmentException("Service doesn't exist"));
        boolean employeeExists = appointment.employeeId() == null
                || (appointment.tenant() == null
                        ? employeeRepository.findByIdOptional(appointment.employeeId()).isPresent()
                        : employeeRepository.count("id = ?1 and tenant = ?2",
                                appointment.employeeId(), appointment.tenant()) > 0);
        if (!employeeExists) {
            throw new AppointmentException("Employee doesn't exist");
        }
        LocalTime endTime = appointment.endTime();
        if (endTime == null) {
            if (service == null) {
                throw new AppointmentException("Appointment end time is required without a service");
            }
            endTime = appointment.startTime().plusMinutes(service.durationInMinute());
        }
        if (!endTime.isAfter(appointment.startTime())) {
            throw new AppointmentException("Appointment end time must be after start time");
        }
        return new Appointment(appointment.id(), appointment.date(), appointment.startTime(), endTime,
                appointment.serviceId(), appointment.employeeId(), appointment.customerId(),
                appointment.tenant(), null);
    }

    private void validateAvailability(Appointment appointment) {
        boolean available = appointment.tenant() == null
                ? appointmentRepository.isAvailable(appointment.id(), appointment.date(), appointment.startTime(),
                        appointment.serviceId(), appointment.employeeId())
                : appointmentRepository.isAvailable(appointment.id(), appointment.date(), appointment.startTime(),
                        appointment.serviceId(), appointment.employeeId(), appointment.tenant());
        boolean allowedByRules = appointment.tenant() == null || appointment.serviceId() == null
                ? availabilityRuleManager.isAvailable(appointment.serviceId(), appointment.date(),
                        appointment.startTime(), appointment.endTime())
                : availabilityRuleManager.isAvailable(appointment.tenant(), appointment.serviceId(),
                        appointment.date(), appointment.startTime(), appointment.endTime());
        if (!available || !allowedByRules) {
            throw new AppointmentException("Appointment is not available");
        }
    }

    private Customer validateCustomer(Long customerId, String tenant) {
        Customer customer = (tenant == null
                ? customerRepositoryImpl.findById(customerId)
                : customerRepositoryImpl.findById(customerId, tenant))
                .orElseThrow(() -> new AppointmentException("Customer doesn't exist"));
        if (tenant != null && !tenant.equals(customer.getTenant())) {
            throw new AppointmentException("Customer doesn't belong to the appointment tenant");
        }
        return customer;
    }

    private void validateAppointmentDate(LocalDate date) {
        if (Objects.isNull(date)) {
            throw new AppointmentException("Appointment date is required");
        }
        if (date.isBefore(LocalDate.now())) {
            throw new AppointmentException("Appointment date cannot be in the past");
        }
    }

}
