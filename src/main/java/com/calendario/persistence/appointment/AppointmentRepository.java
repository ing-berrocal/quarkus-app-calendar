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
        appointmentEntity.setServiceId(appointment.serviceId());
        appointmentEntity.setEmployeeId(appointment.employeeId());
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

        byId.setServiceId(appointment.serviceId());
        byId.setEmployeeId(appointment.employeeId());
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
        var instance = serviceInstanceRepository.findByIdOptional(serviceInstanceId);
        if (instance.isEmpty()) {
            return false;
        }
        var entity = instance.get();
        Long employeeId = entity.getEmployee() == null ? null : entity.getEmployee().getId();
        String query = "appointmentDate = :queryDate AND appointmentTime = :queryTime AND "
                + (employeeId == null ? "(serviceId = :serviceId AND employeeId IS NULL)"
                        : "((serviceId = :serviceId AND employeeId IS NULL) OR employeeId = :employeeId)");
        Parameters parameters = Parameters.with("queryDate", queryDate).and("queryTime", queryTime)
                .and("serviceId", entity.getService().getId());
        if (employeeId != null) {
            parameters.and("employeeId", employeeId);
        }
        return appointmentRepository.count(query, parameters) == 0L;
    }

    public boolean isAvailable(Long appointmentId, LocalDate queryDate,
            LocalTime queryTime, Long serviceId, Long employeeId) {
        if (serviceId == null && employeeId == null) {
            return true;
        }
        String query = "appointmentDate = :queryDate AND appointmentTime = :queryTime";
        Parameters parameters = Parameters.with("queryDate", queryDate).and("queryTime", queryTime);
        if (appointmentId != null) {
            query += " AND id <> :appointmentId";
            parameters.and("appointmentId", appointmentId);
        }
        if (serviceId != null && employeeId != null) {
            query += " AND (employeeId = :employeeId OR (serviceId = :serviceId AND employeeId IS NULL))";
            parameters.and("serviceId", serviceId).and("employeeId", employeeId);
        } else if (serviceId != null) {
            query += " AND serviceId = :serviceId";
            parameters.and("serviceId", serviceId);
        } else {
            query += " AND employeeId = :employeeId";
            parameters.and("employeeId", employeeId);
        }
        return appointmentRepository.count(query, parameters) == 0L;
    }

    public int[] getAppointment(LocalDate queryDate, Optional<Long> serviceInstanceId){
        if (serviceInstanceId.isEmpty()) {
            return new int[0];
        }
        var instance = serviceInstanceRepository.findByIdOptional(serviceInstanceId.get());
        if (instance.isEmpty()) {
            return new int[0];
        }
        var entity = instance.get();
        Long employeeId = entity.getEmployee() == null ? null : entity.getEmployee().getId();
        String query = "appointmentDate = :queryDate AND status IN :statuses AND "
                + (employeeId == null ? "(serviceId = :serviceId AND employeeId IS NULL)"
                        : "((serviceId = :serviceId AND employeeId IS NULL) OR employeeId = :employeeId)");
        Parameters parameters = Parameters.with("queryDate", queryDate)
                .and("serviceId", entity.getService().getId()).and("statuses", ACTIVE_STATUSES);
        if (employeeId != null) {
            parameters.and("employeeId", employeeId);
        }
        return appointmentRepository.list(query, parameters)
                .stream().map(AppointmentEntity::getAppointmentTime)
                .mapToInt(time -> time.toSecondOfDay() / 60).distinct().toArray();
    }

    public List<AppointmentView> getAppointmentList(LocalDate queryDate, Optional<Long> serviceId){
        return getStreamAppointment(queryDate, serviceId)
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

    public List<AppointmentDailyCount> getDailyCounts(LocalDate startDate, LocalDate endDate) {
        return appointmentRepository.getEntityManager().createQuery(
                "select new com.calendario.persistence.appointment.AppointmentDailyCount("
                + "a.appointmentDate, count(a)) from AppointmentEntity a "
                + "where a.appointmentDate between :startDate and :endDate and a.status in :statuses "
                + "group by a.appointmentDate",
                AppointmentDailyCount.class)
                .setParameter("startDate", startDate)
                .setParameter("endDate", endDate)
                .setParameter("statuses", ACTIVE_STATUSES)
                .getResultList();
    }

    private Stream<AppointmentViewEntity> getStreamAppointment(LocalDate queryDate, Optional<Long> serviceId){
        return serviceId.map(id->
            appointmentViewRepository.list("#AppointmentView.byServiceId",Parameters.with("queryDate", queryDate).and("serviceId", id))
        )
        .orElseGet(()->
            appointmentViewRepository.list("#AppointmentView.byDate",Parameters.with("queryDate", queryDate))
        )
        .stream();
    }

    public boolean hasActiveAppointmentForService(Long customerId, Long serviceId) {
        long count = appointmentRepository.count(
            "FROM AppointmentEntity a WHERE a.customerId = :customerId " +
            "AND a.serviceId = :serviceId " +
            "AND a.status IN :statuses",
            Parameters.with("customerId", customerId).and("serviceId", serviceId)
                    .and("statuses", ACTIVE_STATUSES)
        );
        
        return count > 0;
    }

    private Appointment toAppointment(AppointmentEntity entity, boolean includeDate) {
        return new Appointment(entity.getId(), includeDate ? entity.getAppointmentDate() : null, entity.getAppointmentTime(),
                entity.getAppointmentTimeEnd(), entity.getServiceId(), entity.getEmployeeId(), entity.getCustomerId(),
                AppointmentStatus.valueOf(entity.getStatus()));
    }

    private AppointmentView toAppointmentView(AppointmentViewEntity entity, boolean includeCustomerId) {
        AppointmentStatus status = AppointmentStatus.valueOf(entity.getStatus());
        return new AppointmentView(entity.getId(), entity.getAppointmentDate(), entity.getAppointmentTime(),
                entity.getAppointmentTimeEnd(), entity.getServiceId(), entity.getEmployeeId(),
                includeCustomerId ? entity.getCustomerId() : null,
                entity.getFullname(), entity.getEmail(), entity.getTelephoneNumber(), entity.getServiceDescription(),
                status.isActive(), status);
    }

}
