package com.calendario.persistence.appointment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import com.calendario.app.exception.AppointmentException;
import com.calendario.app.model.Appointment;
import com.calendario.app.model.AppointmentStatus;
import com.calendario.app.model.AppointmentView;
import com.calendario.persistence.service.ServiceEntity;
import com.calendario.persistence.service.ServiceInstanceEntity;
import com.calendario.persistence.service.ServiceInstanceEntityRepository;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.quarkus.panache.common.Parameters;
import io.quarkus.test.InjectMock;
import io.quarkus.test.component.QuarkusComponentTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

@QuarkusComponentTest
class AppointmentRepositoryTest {

    @Inject
    AppointmentRepository repository;

    @InjectMock
    AppointmentEntityRepository appointments;

    @InjectMock
    AppointmentStatusHistoryEntityRepository history;

    @InjectMock
    AppointmentViewEntityRepository views;

    @InjectMock
    ServiceInstanceEntityRepository serviceInstances;

    @Test
    void createsAppointmentWithCreatedStatus() throws Exception {
        Appointment input = new Appointment(null, LocalDate.of(2026, 12, 21),
                LocalTime.of(10, 0), LocalTime.of(10, 30), 1L, 3L, 2L, "tenant-a", null);

        Appointment result = repository.addAppointment(input);

        ArgumentCaptor<AppointmentEntity> saved = ArgumentCaptor.forClass(AppointmentEntity.class);
        verify(appointments).persistAndFlush(saved.capture());
        assertEquals("CREATED", saved.getValue().getStatus());
        assertEquals(1L, saved.getValue().getServiceId());
        assertEquals(3L, saved.getValue().getEmployeeId());
        assertEquals("tenant-a", saved.getValue().getTenant());
        assertEquals("tenant-a", result.tenant());
        assertEquals(AppointmentStatus.CREATED, result.status());
        assertEquals("Creada", new ObjectMapper().findAndRegisterModules().valueToTree(result).get("status").asText());
    }

    @Test
    void dailyCalendarQueryIncludesTenant() {
        LocalDate date = LocalDate.of(2026, 12, 21);
        when(views.list(eq("#AppointmentView.byDateAndTenant"), any(Parameters.class)))
                .thenReturn(List.of());

        assertTrue(repository.getAppointmentList(date, Optional.empty(), "tenant-a").isEmpty());

        ArgumentCaptor<Parameters> parameters = ArgumentCaptor.forClass(Parameters.class);
        verify(views).list(eq("#AppointmentView.byDateAndTenant"), parameters.capture());
        assertEquals("tenant-a", parameters.getValue().map().get("tenant"));
    }

    @Test
    void recordsStatusChangeAndRejectsSameStatus() {
        AppointmentEntity entity = new AppointmentEntity();
        entity.setId(12L);
        entity.setStatus("CREATED");
        entity.setAppointmentDate(LocalDate.now());
        when(appointments.findById(12L)).thenReturn(entity);

        Appointment result = repository.editStatus(12L, AppointmentStatus.CONFIRMED, "Confirmed");

        assertEquals(AppointmentStatus.CONFIRMED, result.status());
        assertEquals("CONFIRMED", entity.getStatus());
        ArgumentCaptor<AppointmentStatusHistoryEntity> saved =
                ArgumentCaptor.forClass(AppointmentStatusHistoryEntity.class);
        verify(history).persistAndFlush(saved.capture());
        assertEquals(12L, saved.getValue().getAppointmentId());
        assertEquals("CREATED", saved.getValue().getPreviousStatus());
        assertEquals("CONFIRMED", saved.getValue().getNewStatus());
        assertEquals("Confirmed", saved.getValue().getNote());
        assertEquals(entity.getUpdatedDate(), saved.getValue().getChangedAt());
        assertThrows(AppointmentException.class,
                () -> repository.editStatus(12L, AppointmentStatus.CONFIRMED, "Repeated"));
        verify(history).persistAndFlush(any(AppointmentStatusHistoryEntity.class));
    }

    @Test
    void rejectsStatusChangeForPastAppointment() {
        AppointmentEntity entity = new AppointmentEntity();
        entity.setId(12L);
        entity.setStatus("CREATED");
        entity.setAppointmentDate(LocalDate.now().minusDays(1));
        when(appointments.findById(12L)).thenReturn(entity);

        assertThrows(AppointmentException.class,
                () -> repository.editStatus(12L, AppointmentStatus.CANCELLED, "Cancelled"));

        assertEquals("CREATED", entity.getStatus());
        verify(history, never()).persistAndFlush(any(AppointmentStatusHistoryEntity.class));
    }

    @Test
    void rejectsChangesToMissingAppointment() {
        assertThrows(AppointmentException.class,
                () -> repository.editStatus(99L, AppointmentStatus.CANCELLED, "Cancelled"));
        verify(history, never()).persistAndFlush(any(AppointmentStatusHistoryEntity.class));
    }

    @Test
    void rejectsReschedulingPastAppointment() {
        LocalDate pastDate = LocalDate.now().minusDays(1);
        AppointmentEntity entity = new AppointmentEntity();
        entity.setId(12L);
        entity.setAppointmentDate(pastDate);
        when(appointments.findById(12L)).thenReturn(entity);

        assertThrows(AppointmentException.class,
                () -> repository.editAppointment(new Appointment(
                        12L, LocalDate.now().plusDays(1), LocalTime.of(10, 0),
                        LocalTime.of(10, 30), 1L, null, null)));

        assertEquals(pastDate, entity.getAppointmentDate());
    }

    @Test
    void calendarReturnsStatusAndActiveFlagForEveryStatus() {
        LocalDate date = LocalDate.of(2026, 12, 21);
        List<AppointmentViewEntity> entries = Arrays.stream(AppointmentStatus.values()).map(status -> {
            AppointmentViewEntity entity = new AppointmentViewEntity();
            entity.setStatus(status.name());
            entity.setAppointmentTime(LocalTime.of(10, 0));
            entity.setAppointmentTimeEnd(LocalTime.of(10, 30));
            return entity;
        }).toList();
        when(views.list(eq("#AppointmentView.byDate"), any(Parameters.class))).thenReturn(entries);
        when(views.list(eq("#AppointmentView.byRangeDate"), any(Parameters.class))).thenReturn(entries);

        List<AppointmentView> daily = repository.getAppointmentList(date, Optional.empty());
        List<AppointmentView> range = repository.getAppointmentList(date, date);
        for (int i = 0; i < AppointmentStatus.values().length; i++) {
            AppointmentStatus status = AppointmentStatus.values()[i];
            assertEquals(status, daily.get(i).status());
            assertEquals(status.isActive(), daily.get(i).confirmed());
            assertEquals(status.isActive(), range.get(i).confirmed());
        }
        assertEquals("Creada", new ObjectMapper().findAndRegisterModules()
                .valueToTree(daily.get(0)).get("status").asText());
    }

    @Test
    void scheduleAndCustomerQueriesUseActiveStatuses() {
        LocalDate date = LocalDate.of(2026, 12, 21);
        ServiceEntity service = new ServiceEntity();
        service.setId(4L);
        ServiceInstanceEntity instance = new ServiceInstanceEntity();
        instance.setService(service);
        when(serviceInstances.findByIdOptional(1L)).thenReturn(Optional.of(instance));
        repository.getAppointment(date, Optional.of(1L));
        ArgumentCaptor<Parameters> scheduleParameters = ArgumentCaptor.forClass(Parameters.class);
        verify(appointments).list(any(String.class), scheduleParameters.capture());
        assertEquals(List.of("CREATED", "CONFIRMED"), scheduleParameters.getValue().map().get("statuses"));

        when(appointments.count(any(String.class), any(Parameters.class))).thenReturn(1L, 0L);
        assertTrue(repository.hasActiveAppointmentForService(2L, 1L));
        assertFalse(repository.hasActiveAppointmentForService(2L, 1L));
        ArgumentCaptor<Parameters> customerParameters = ArgumentCaptor.forClass(Parameters.class);
        verify(appointments, org.mockito.Mockito.times(2)).count(any(String.class), customerParameters.capture());
        assertEquals(List.of("CREATED", "CONFIRMED"), customerParameters.getValue().map().get("statuses"));
    }

    @Test
    void scheduleQueryFiltersAppointmentsByTenant() {
        LocalDate date = LocalDate.of(2026, 12, 21);
        ServiceEntity service = new ServiceEntity();
        service.setId(4L);
        ServiceInstanceEntity instance = new ServiceInstanceEntity();
        instance.setService(service);
        when(serviceInstances.findByIdOptional(1L)).thenReturn(Optional.of(instance));

        repository.getAppointment(date, Optional.of(1L), "tenant-a");

        ArgumentCaptor<String> query = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Parameters> parameters = ArgumentCaptor.forClass(Parameters.class);
        verify(appointments).list(query.capture(), parameters.capture());
        assertTrue(query.getValue().contains("tenant = :tenant"));
        assertEquals("tenant-a", parameters.getValue().map().get("tenant"));
    }
}
