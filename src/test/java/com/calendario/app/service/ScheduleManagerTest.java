package com.calendario.app.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import com.calendario.app.model.AvailabilityRuleRecurrence;
import com.calendario.app.model.Service;
import com.calendario.app.model.ServiceAvailabilityRule;
import com.calendario.app.model.ServiceInstanceState;
import com.calendario.domain.infrastructure.service.ServiceBeanImplementation;
import com.calendario.domain.model.ServiceInstance;
import com.calendario.persistence.appointment.AppointmentRepository;

import io.quarkus.test.component.QuarkusComponentTest;
import io.quarkus.test.InjectMock;
import jakarta.inject.Inject;
import model.Tuple;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;

@QuarkusComponentTest
class ScheduleManagerTest {

    @Inject
    ScheduleManager scheduleManager;

    @InjectMock
    AppointmentRepository appointmentRepository;

    @InjectMock
    ServiceBeanImplementation serviceBeanImplementation;

    @InjectMock
    ServiceAvailabilityRuleManager availabilityRuleManager;

    @Test
    void getScheduleAvailable_blocksSlotsOverlappingRecurringTimeRange() {
        LocalDate monday = LocalDate.of(2025, 10, 20);
        Service service = new Service(3L, "Test", "Test service", 30, 1);
        ServiceInstance instance = new ServiceInstance(8L, "Employee", ServiceInstanceState.ACTIVE);
        ServiceAvailabilityRule rule = new ServiceAvailabilityRule(
                1L,
                3L,
                AvailabilityRuleRecurrence.WEEKLY,
                null,
                DayOfWeek.MONDAY,
                LocalTime.of(8, 15),
                LocalTime.of(8, 45));

        Mockito.when(appointmentRepository.getAppointment(eq(monday), any()))
                .thenReturn(new int[0]);
        Mockito.when(availabilityRuleManager.findApplicableRules(3L, monday))
                .thenReturn(List.of(rule));

        Tuple[] schedule = scheduleManager.getScheduleAvailable(monday, service, List.of(instance));

        assertEquals(0, schedule[0].count());
        assertEquals(0, schedule[1].count());
        assertEquals(1, schedule[2].count());
    }

    @Test
    void getScheduleAvailable_blocksEverySlotForSpecificFullDayRule() {
        LocalDate blockedDate = LocalDate.of(2025, 12, 25);
        Service service = new Service(3L, "Test", "Test service", 30, 1);
        ServiceInstance instance = new ServiceInstance(8L, "Employee", ServiceInstanceState.ACTIVE);
        ServiceAvailabilityRule rule = new ServiceAvailabilityRule(
                2L,
                3L,
                AvailabilityRuleRecurrence.DATE,
                blockedDate,
                null,
                null,
                null);

        Mockito.when(appointmentRepository.getAppointment(eq(blockedDate), any()))
                .thenReturn(new int[0]);
        Mockito.when(availabilityRuleManager.findApplicableRules(3L, blockedDate))
                .thenReturn(List.of(rule));

        Tuple[] schedule = scheduleManager.getScheduleAvailable(blockedDate, service, List.of(instance));

        assertEquals(20, schedule.length);
        for (Tuple slot : schedule) {
            assertEquals(0, slot.count());
        }
    }

    @Test
    void getScheduleAvailable_appliesGlobalRuleToService() {
        LocalDate blockedDate = LocalDate.of(2025, 12, 25);
        Service service = new Service(3L, "Test", "Test service", 30, 1);
        ServiceInstance instance = new ServiceInstance(8L, "Employee", ServiceInstanceState.ACTIVE);
        ServiceAvailabilityRule globalRule = new ServiceAvailabilityRule(
                12L,
                null,
                AvailabilityRuleRecurrence.DATE,
                blockedDate,
                null,
                null,
                null);

        Mockito.when(appointmentRepository.getAppointment(eq(blockedDate), any()))
                .thenReturn(new int[0]);
        Mockito.when(availabilityRuleManager.findApplicableRules(3L, blockedDate))
                .thenReturn(List.of(globalRule));

        Tuple[] schedule = scheduleManager.getScheduleAvailable(blockedDate, service, List.of(instance));

        assertEquals(20, schedule.length);
        for (Tuple slot : schedule) {
            assertEquals(0, slot.count());
        }
    }

    @Test
    void getScheduleAvailable_scopesServiceInstancesAndAppointmentsToTenant() {
        LocalDate date = LocalDate.of(2025, 10, 20);
        Service service = new Service(3L, "Test", "Test service", 30, 1);
        ServiceInstance instance = new ServiceInstance(8L, "Employee", ServiceInstanceState.ACTIVE);
        Mockito.when(serviceBeanImplementation.getService("tenant-a", 3L)).thenReturn(service);
        Mockito.when(serviceBeanImplementation.getInstanceService("tenant-a", 3L)).thenReturn(List.of(instance));
        Mockito.when(appointmentRepository.getAppointment(eq(date), any(), eq("tenant-a")))
                .thenReturn(new int[0]);
        Mockito.when(availabilityRuleManager.findApplicableRules(3L, date, "tenant-a")).thenReturn(List.of());

        scheduleManager.getScheduleAvailable(date, 3L, "tenant-a");

        Mockito.verify(serviceBeanImplementation).getService("tenant-a", 3L);
        Mockito.verify(serviceBeanImplementation).getInstanceService("tenant-a", 3L);
        Mockito.verify(appointmentRepository).getAppointment(eq(date), any(), eq("tenant-a"));
        Mockito.verify(availabilityRuleManager).findApplicableRules(3L, date, "tenant-a");
    }
}
