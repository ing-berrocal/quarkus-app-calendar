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
import com.calendario.domain.model.ServiceInstance;
import com.calendario.persistence.appointment.AppointmentRepository;
import com.calendario.persistence.customer.CustomerRepositoryImpl;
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

    public List<AppointmentView> getAppointment(LocalDate queryDate,Optional<Long> serviceId){

        return appointmentRepository.getAppointmentList(queryDate, serviceId,Optional.empty());
    }
    
    public List<AppointmentView> getRangeAppointment(LocalDate initDate, LocalDate endDate) {
        
        return appointmentRepository.getAppointmentList(initDate, endDate);
    }

    public Appointment createAppointment(Appointment appointment) {

        validateAppointmentDate(appointment.date());

        if (Objects.isNull(appointment.startTime())) {
            throw new AppointmentException("Appointment start time is required");
        }

        if (Objects.nonNull(appointment.endTime())
                && !appointment.endTime().isAfter(appointment.startTime())) {
            throw new AppointmentException("Appointment end time must be after start time");
        }

        validateServiceInstance(appointment.serviceInstanceId());

        if (Objects.isNull(appointment.endTime())) {
            Integer durationInMinutes = serviceRepository
                    .getDurationInMinutesByServiceInstanceId(appointment.serviceInstanceId())
                    .orElseThrow(() -> new AppointmentException("Service duration doesn't exist"));
            appointment = new Appointment(
                    appointment.id(),
                    appointment.date(),
                    appointment.startTime(),
                    appointment.startTime().plusMinutes(durationInMinutes),
                    appointment.serviceInstanceId(),
                    appointment.customerId()
            );
        }
        if(Objects.nonNull(appointment.customerId())){
            validateCustomer(appointment.customerId());
            
            if(appointmentRepository.hasActiveAppointmentForService(appointment.customerId(), appointment.serviceInstanceId())){
                throw new AppointmentException("Customer already has an active appointment for this service");
            }
        }

        if (!appointmentRepository.isAvailable(
                appointment.date(),
                appointment.startTime(),
                appointment.serviceInstanceId())
                || !availabilityRuleManager.isAvailableForServiceInstance(
                        appointment.date(),
                        appointment.startTime(),
                        appointment.endTime(),
                        appointment.serviceInstanceId())) {
            throw new AppointmentException("Appointment is not available");
        }

        return appointmentRepository.addAppointment(appointment);
    }

    public Appointment updateAppointment(Appointment appointment) {
        if (Objects.isNull(appointment.id())) {
            throw new AppointmentException("Appointment ID is required");
        }
        if (Objects.isNull(appointment.startTime())) {
            throw new AppointmentException("Appointment start time is required");
        }
        if (Objects.isNull(appointment.date())) {
            throw new AppointmentException("Appointment date is required");
        }

        validateAppointmentDate(appointment.date());

        validateServiceInstance(appointment.serviceInstanceId());

        Integer durationInMinutes = serviceRepository
                .getDurationInMinutesByServiceInstanceId(appointment.serviceInstanceId())
                .orElseThrow(() -> new AppointmentException("Service duration doesn't exist"));

        Appointment updatedAppointment = new Appointment(
                appointment.id(),
                appointment.date(),
                appointment.startTime(),
                appointment.startTime().plusMinutes(durationInMinutes),
                appointment.serviceInstanceId(),
                null);

        if (!appointmentRepository.isAvailable(
                appointment.id(),
                appointment.date(),
                appointment.startTime(),
                appointment.serviceInstanceId())
                || !availabilityRuleManager.isAvailableForServiceInstance(
                        appointment.date(),
                        appointment.startTime(),
                        updatedAppointment.endTime(),
                        appointment.serviceInstanceId())) {
            throw new AppointmentException("Appointment is not available");
        }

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

        return appointmentRepository.editStatus(appointment.id(), newStatus, note.trim());
    }

    private ServiceInstance validateServiceInstance(Long serviceInstanceId) {
        return serviceRepository.getServiceInstanceById(serviceInstanceId)
        .orElseThrow(() -> new AppointmentException("ServiceInstance doesn't exist"));
    }

    private Customer validateCustomer(Long customerId) {
        // TODO Auto-generated method stub
        return customerRepositoryImpl.findById(customerId)
        .orElseThrow(() -> new AppointmentException("Customer doesn't exist"));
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
