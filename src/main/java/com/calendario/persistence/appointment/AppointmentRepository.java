package com.calendario.persistence.appointment;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import com.calendario.app.model.Appointment;
import com.calendario.app.model.AppointmentStatus;
import com.calendario.app.model.AppointmentView;
import com.calendario.app.exception.AppointmentException;
import com.calendario.persistence.service.ServiceInstanceEntityRepository;

import io.quarkus.panache.common.Parameters;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class AppointmentRepository {

    private static final List<String> ACTIVE_STATUSES = List.of(
            AppointmentStatus.CREATED.name(), AppointmentStatus.CONFIRMED.name());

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
        appointmentEntity.setStatus(AppointmentStatus.CREATED.name());

        appointmentRepository.persistAndFlush(appointmentEntity);

        return toAppointment(appointmentEntity, false);
    }

    @Transactional
    public Appointment editStatus(Long appointmentId, AppointmentStatus status, String note) {
        AppointmentEntity byId = appointmentRepository.findById(appointmentId);
        if (byId == null) {
            throw new AppointmentException("Appointment doesn't exist");
        }

        if (byId.getAppointmentDate().isBefore(LocalDate.now())) {
            throw new AppointmentException("Appointment date cannot be in the past");
        }

        if (byId.getStatus().equals(status.name())) {
            throw new AppointmentException("Appointment already has this status");
        }

        String previousStatus = byId.getStatus();
        LocalDateTime changedAt = LocalDateTime.now();
        byId.setStatus(status.name());
        byId.setUpdatedDate(changedAt);
        appointmentRepository.persistAndFlush(byId);

        AppointmentStatusHistoryEntity history = new AppointmentStatusHistoryEntity();
        history.setAppointmentId(byId.getId());
        history.setPreviousStatus(previousStatus);
        history.setNewStatus(status.name());
        history.setNote(note);
        history.setChangedAt(changedAt);
        appointmentStatusHistoryRepository.persistAndFlush(history);

        return toAppointment(byId, false);
    }

    @Transactional
    public Appointment editAppointment(Appointment appointment) {
        AppointmentEntity byId = appointmentRepository.findById(appointment.id());
        if (byId == null) {
            throw new AppointmentException("Appointment doesn't exist");
        }

        if (byId.getAppointmentDate().isBefore(LocalDate.now())) {
            throw new AppointmentException("Appointment date cannot be in the past");
        }

        byId.setServiceInstance(appointment.serviceInstanceId());
        byId.setAppointmentDate(appointment.date());
        byId.setAppointmentTime(appointment.startTime());
        byId.setAppointmentTimeEnd(appointment.endTime());
        byId.setUpdatedDate(LocalDateTime.now());
        appointmentRepository.persistAndFlush(byId);

        return toAppointment(byId, true);
    }

    @Transactional
    public Appointment cancelAppointment(Appointment appointment) {
        return editStatus(appointment.id(), AppointmentStatus.CANCELLED, "Appointment cancelled");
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
        .map(a -> toAppointmentView(a, true))
        .toList();
    }
    
    public List<AppointmentView> getAppointmentList(LocalDate initDate, LocalDate endDate) {
        //byRangeDate
        return appointmentViewRepository.list("#AppointmentView.byRangeDate",Parameters.with("initDate", initDate)
        .and("endDate", endDate))
        .stream()
        .map(a -> toAppointmentView(a, false))
        .toList();
    }

    public List<AppointmentMonthlyCount> getMonthlyCounts(LocalDate startDate, LocalDate endDate) {
        return appointmentRepository.getEntityManager().createQuery(
                "select new com.calendario.persistence.appointment.AppointmentMonthlyCount("
                + "year(a.appointmentDate), month(a.appointmentDate), a.status, count(a)) "
                + "from AppointmentEntity a "
                + "where a.appointmentDate between :startDate and :endDate and a.status in :statuses "
                + "group by year(a.appointmentDate), month(a.appointmentDate), a.status",
                AppointmentMonthlyCount.class)
                .setParameter("startDate", startDate)
                .setParameter("endDate", endDate)
                .setParameter("statuses", ACTIVE_STATUSES)
                .getResultList();
    }

    private Stream<AppointmentViewEntity> getStreamAppointment(LocalDate queryDate, Optional<Long> serviceId, Optional<Long> serviceInstanceId){
        return serviceId.map(id->
            appointmentViewRepository.list("#AppointmentView.byServiceId",Parameters.with("queryDate", queryDate).and("serviceId", id))
        )
        .or(()->serviceInstanceId.map(s->
            appointmentViewRepository.list("#AppointmentView.byStatus",Parameters.with("queryDate", queryDate).and("serviceInstance", s)
            .and("statuses", ACTIVE_STATUSES))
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
        
        long count = appointmentRepository.count(
            "FROM AppointmentEntity a WHERE a.customerId = :customerId " +
            "AND a.serviceInstance IN (" +
            "  SELECT si.id FROM ServiceInstanceEntity si WHERE si.service.id = :serviceId" +
            ") " +
            "AND a.status IN :statuses",
            Parameters.with("customerId", customerId).and("serviceId", serviceId)
                    .and("statuses", ACTIVE_STATUSES)
        );
        
        return count > 0;
    }

    private Appointment toAppointment(AppointmentEntity entity, boolean includeDate) {
        return new Appointment(entity.getId(), includeDate ? entity.getAppointmentDate() : null, entity.getAppointmentTime(),
                entity.getAppointmentTimeEnd(), entity.getServiceInstance(), entity.getCustomerId(),
                AppointmentStatus.valueOf(entity.getStatus()));
    }

    private AppointmentView toAppointmentView(AppointmentViewEntity entity, boolean includeCustomerId) {
        AppointmentStatus status = AppointmentStatus.valueOf(entity.getStatus());
        return new AppointmentView(entity.getId(), entity.getAppointmentDate(), entity.getAppointmentTime(),
                entity.getAppointmentTimeEnd(), entity.getServiceInstance(),
                includeCustomerId ? entity.getCustomerId() : null,
                entity.getFullname(), entity.getEmail(), entity.getTelephoneNumber(), entity.getServiceDescription(),
                status.isActive(), status);
    }

}
