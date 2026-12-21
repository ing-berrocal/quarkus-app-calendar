package com.calendario.persistence.appointment;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import com.calendario.app.model.Appointment;
import com.calendario.app.model.AppointmentView;
import com.calendario.persistence.service.ServiceInstanceEntityRepository;

import io.quarkus.panache.common.Parameters;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class AppointmentRepository {
    
    @Inject
    private AppointmentEntityRepository appointmentRepository;
    
    @Inject
    private AppointmentViewEntityRepository appointmentViewRepository;
    
    @Inject
    private ServiceInstanceEntityRepository serviceInstanceRepository;

    @Inject
    private AppointmentStatusHistoryEntityRepository appointmentStatusHistoryRepository;

    @Transactional
    public Appointment addAppointment(Appointment appointment) {

        AppointmentEntity appointmentEntity = new AppointmentEntity();
        appointmentEntity.setServiceInstance(appointment.serviceInstanceId()); 
        appointmentEntity.setCustomerId(appointment.customerId());
        appointmentEntity.setCreatedDate(LocalDateTime.now());
        appointmentEntity.setUpdatedDate(LocalDateTime.now());

        appointmentEntity.setAppointmentDate(appointment.date());
        appointmentEntity.setAppointmentTime(appointment.startTime());
        appointmentEntity.setAppointmentTimeEnd(appointment.endTime());
        appointmentEntity.setStatus("A");

        appointmentRepository.persistAndFlush(appointmentEntity);

        return new Appointment(appointmentEntity.getId(),null,appointmentEntity.getAppointmentTime(),appointmentEntity.getAppointmentTimeEnd(),appointmentEntity.getServiceInstance(),appointmentEntity.getCustomerId());
    }

    @Transactional
    public Appointment editStatus(Long appointmentId, String status, String note) {
        AppointmentEntity byId = appointmentRepository.findById(appointmentId);
        if (byId == null) {
            throw new com.calendario.app.exception.AppointmentException("Appointment doesn't exist");
        }

        if (byId.getStatus().equals(status)) {
            throw new com.calendario.app.exception.AppointmentException("Appointment already has this status");
        }

        String previousStatus = byId.getStatus();
        LocalDateTime changedAt = LocalDateTime.now();
        byId.setStatus(status);
        byId.setUpdatedDate(changedAt);
        appointmentRepository.persistAndFlush(byId);

        AppointmentStatusHistoryEntity history = new AppointmentStatusHistoryEntity();
        history.setAppointmentId(byId.getId());
        history.setPreviousStatus(previousStatus);
        history.setNewStatus(status);
        history.setNote(note);
        history.setChangedAt(changedAt);
        appointmentStatusHistoryRepository.persistAndFlush(history);

        return new Appointment(byId.getId(),null,byId.getAppointmentTime(),byId.getAppointmentTimeEnd(),byId.getServiceInstance(),byId.getCustomerId());
    }

    @Transactional
    public Appointment editAppointment(Appointment appointment) {
        AppointmentEntity byId = appointmentRepository.findById(appointment.id());
        if (byId == null) {
            throw new com.calendario.app.exception.AppointmentException("Appointment doesn't exist");
        }

        byId.setServiceInstance(appointment.serviceInstanceId());
        byId.setAppointmentDate(appointment.date());
        byId.setAppointmentTime(appointment.startTime());
        byId.setAppointmentTimeEnd(appointment.endTime());
        byId.setUpdatedDate(LocalDateTime.now());
        appointmentRepository.persistAndFlush(byId);

        return new Appointment(
                byId.getId(),
                byId.getAppointmentDate(),
                byId.getAppointmentTime(),
                byId.getAppointmentTimeEnd(),
                byId.getServiceInstance(),
                byId.getCustomerId());
    }

    @Transactional
    public Appointment cancelAppointment(Appointment appointment) {
        return editStatus(appointment.id(), "C", "Appointment cancelled");
    }

    public boolean isAvailable(LocalDate queryDate, LocalTime queryTime, Long serviceInstanceId) {
        return appointmentRepository.count("#Appointment.byCountDate",
        Parameters.with("queryDate", queryDate)
        .and("queryTime", queryTime) 
        .and("serviceInstanceId", serviceInstanceId)) == 0L;
    }

    public boolean isAvailable(Long appointmentId, LocalDate queryDate,
            LocalTime queryTime, Long serviceInstanceId) {
        return appointmentRepository.count("#Appointment.byCountDateExcludingId",
        Parameters.with("queryDate", queryDate)
        .and("queryTime", queryTime)
        .and("serviceInstanceId", serviceInstanceId)
        .and("appointmentId", appointmentId)) == 0L;
    }

    public int[] getAppointment(LocalDate queryDate, Optional<Long> serviceInstanceId){
        return getStreamAppointment(queryDate, Optional.empty(),serviceInstanceId)
        .map(AppointmentViewEntity::getAppointmentTime)
        .mapToInt(e->e.toSecondOfDay()/60)
        .toArray();
    }

    public List<AppointmentView> getAppointmentList(LocalDate queryDate, Optional<Long> serviceId, Optional<Long> serviceInstanceId){
        return getStreamAppointment(queryDate, serviceId, serviceInstanceId)
        .map(a->new AppointmentView(a.getId(),
        a.getAppointmentDate(),
        a.getAppointmentTime(),a.getAppointmentTimeEnd(),a.getServiceInstance(),
        a.getCustomerId(),a.getFullname(),a.getEmail(),a.getTelephoneNumber(),a.getServiceDescription(),
        a.getStatus().equals("A")))
        .toList();
    }
    
    public List<AppointmentView> getAppointmentList(LocalDate initDate, LocalDate endDate) {
        //byRangeDate
        return appointmentViewRepository.list("#AppointmentView.byRangeDate",Parameters.with("initDate", initDate)
        .and("endDate", endDate))
        .stream()
        .map(a->new AppointmentView(a.getId(),a.getAppointmentDate(),a.getAppointmentTime(),a.getAppointmentTimeEnd(),a.getServiceInstance(),
        null,a.getFullname(),a.getEmail(),a.getTelephoneNumber(),a.getServiceDescription(),
        true))
        .toList();
    }

    private Stream<AppointmentViewEntity> getStreamAppointment(LocalDate queryDate, Optional<Long> serviceId, Optional<Long> serviceInstanceId){
        return serviceId.map(id->
            appointmentViewRepository.list("#AppointmentView.byServiceId",Parameters.with("queryDate", queryDate).and("serviceId", id))
        )
        .or(()->serviceInstanceId.map(s->
            appointmentViewRepository.list("#AppointmentView.byStatus",Parameters.with("queryDate", queryDate).and("serviceInstance", s)
            .and("status", "A"))
        )).orElseGet(()->
            appointmentViewRepository.list("#AppointmentView.byDate",Parameters.with("queryDate", queryDate))
        )
        .stream();
    }

    public boolean hasActiveAppointmentForService(Long customerId, Long serviceInstanceId) {
        var serviceInstance = serviceInstanceRepository.findByIdOptional(serviceInstanceId);
        
        if (serviceInstance.isEmpty()) {
            return false;
        }
        
        Long serviceId = serviceInstance.get().getService().getId();
        
        long count = appointmentRepository.find(
            "SELECT COUNT(a) FROM AppointmentEntity a " +
            "WHERE a.customerId = :customerId " +
            "AND a.serviceInstance IN (" +
            "  SELECT si.id FROM ServiceInstanceEntity si WHERE si.service.id = :serviceId" +
            ") " +
            "AND a.status = 'A'",
            Parameters.with("customerId", customerId).and("serviceId", serviceId)
        ).count();
        
        return count > 0;
    }

}
