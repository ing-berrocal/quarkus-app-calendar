/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/UnitTests/JUnit5TestClass.java to edit this template
 */
package com.calendario.app.service;

import com.calendario.app.exception.AppointmentException;
import com.calendario.app.model.Appointment;
import com.calendario.app.model.AppointmentStatus;
import com.calendario.app.model.ServiceInstanceState;
import com.calendario.domain.model.ServiceInstance;
import com.calendario.persistence.appointment.AppointmentRepository;
import com.calendario.persistence.service.ServiceRepository;
import io.quarkus.test.InjectMock;
import io.quarkus.test.component.QuarkusComponentTest;
import jakarta.inject.Inject;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

/**
 *
 * @author ITPB-RH
 */
@QuarkusComponentTest
public class AppointmentManagerTest {
    
    @Inject
    AppointmentManager appointmentManager;
    
    @InjectMock
    AppointmentRepository appointmentRepository;

    @InjectMock
    ServiceRepository serviceRepository;

    @InjectMock
    ServiceAvailabilityRuleManager availabilityRuleManager;
    
    @BeforeAll
    public static void setUpClass() {
    }
    
    @AfterAll
    public static void tearDownClass() {
    }
    
    @BeforeEach
    public void setUp() {
        Mockito.when(availabilityRuleManager.isAvailableForServiceInstance(
                ArgumentMatchers.any(LocalDate.class),
                ArgumentMatchers.any(LocalTime.class),
                ArgumentMatchers.any(LocalTime.class),
                ArgumentMatchers.anyLong()))
                .thenReturn(true);
    }
    
    @AfterEach
    public void tearDown() {
    }

    @Test
    public void createAppointment_rejectsEndTimeBeforeStartTime() {
        Appointment appointment = new Appointment(
                null,
                LocalDate.now(),
                LocalTime.of(10, 30),
                LocalTime.of(10, 0),
                1L,
                null);

        AppointmentException exception = Assertions.assertThrows(
                AppointmentException.class,
                () -> appointmentManager.createAppointment(appointment));

        Assertions.assertEquals("Appointment end time must be after start time", exception.getMessage());
    }

    @Test
    public void createAppointment_rejectsPastDate() {
        Appointment appointment = new Appointment(
                null,
                LocalDate.now().minusDays(1),
                LocalTime.of(10, 0),
                null,
                1L,
                null);

        AppointmentException exception = Assertions.assertThrows(
                AppointmentException.class,
                () -> appointmentManager.createAppointment(appointment));

        Assertions.assertEquals("Appointment date cannot be in the past", exception.getMessage());
        Mockito.verifyNoInteractions(appointmentRepository, serviceRepository);
    }

    /**
     * Test of createAppointment method, of class AppointmentManager.
     */
   // @Test
    public void addAppointment() {

        Mockito.when(
                appointmentRepository.isAvailable(
                        ArgumentMatchers.any(LocalDate.class),
                        ArgumentMatchers.any(LocalTime.class),
                        ArgumentMatchers.anyLong())
        ).thenReturn(Boolean.TRUE);
        
        Mockito.when(appointmentRepository.addAppointment(ArgumentMatchers.any(Appointment.class)))
                .thenReturn(new Appointment(null,LocalDate.now(),LocalTime.now(),LocalTime.now().plusHours(1),1L,1L));
        
        Appointment appointment = new Appointment(null,LocalDate.now(),LocalTime.now(),LocalTime.now().plusHours(1),1L,1L);
        
        Assertions.assertDoesNotThrow(()->{        
            appointmentManager.createAppointment(appointment);

        });
    }
    
    @Test
    public void createAppointment_setsEndTimeFromServiceDuration() {
        Mockito.when(serviceRepository.getServiceInstanceById(1L))
                .thenReturn(Optional.of(new ServiceInstance(1L, "Employee", ServiceInstanceState.ACTIVE)));
        Mockito.when(serviceRepository.getDurationInMinutesByServiceInstanceId(1L))
                .thenReturn(Optional.of(30));
        Mockito.when(appointmentRepository.isAvailable(
                ArgumentMatchers.any(LocalDate.class),
                ArgumentMatchers.any(LocalTime.class),
                ArgumentMatchers.eq(1L)))
                .thenReturn(true);
        Mockito.when(appointmentRepository.addAppointment(ArgumentMatchers.any(Appointment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Appointment appointment = new Appointment(
                null,
                LocalDate.now(),
                LocalTime.of(10, 0),
                null,
                1L,
                null);

        Appointment created = appointmentManager.createAppointment(appointment);

        Assertions.assertEquals(LocalTime.of(10, 30), created.endTime());
    }

    @Test
    public void createAppointment_rejectsTimeBlockedByAvailabilityRule() {
        Mockito.when(serviceRepository.getServiceInstanceById(1L))
                .thenReturn(Optional.of(new ServiceInstance(1L, "Employee", ServiceInstanceState.ACTIVE)));
        Mockito.when(appointmentRepository.isAvailable(
                ArgumentMatchers.any(LocalDate.class),
                ArgumentMatchers.any(LocalTime.class),
                ArgumentMatchers.eq(1L)))
                .thenReturn(true);
        Mockito.when(availabilityRuleManager.isAvailableForServiceInstance(
                ArgumentMatchers.any(LocalDate.class),
                ArgumentMatchers.any(LocalTime.class),
                ArgumentMatchers.any(LocalTime.class),
                ArgumentMatchers.eq(1L)))
                .thenReturn(false);

        Appointment appointment = new Appointment(
                null,
                LocalDate.now(),
                LocalTime.of(10, 0),
                LocalTime.of(10, 30),
                1L,
                null);

        AppointmentException exception = Assertions.assertThrows(
                AppointmentException.class,
                () -> appointmentManager.createAppointment(appointment));

        Assertions.assertEquals("Appointment is not available", exception.getMessage());
        Mockito.verify(appointmentRepository, Mockito.never())
                .addAppointment(ArgumentMatchers.any(Appointment.class));
    }

    @Test
    public void updateAppoimentStatus_editsStatusAndIncludesNote() {
        Appointment appointment = new Appointment(12L, null, null, null, null, null);
        Mockito.when(appointmentRepository.editStatus(12L, AppointmentStatus.CANCELLED, "Customer cancelled"))
                .thenReturn(appointment);

        Appointment updated = appointmentManager.updateAppoimentStatus(
                appointment, " cancelled ", " Customer cancelled ");

        Assertions.assertEquals(Long.valueOf(12), updated.id());
        Mockito.verify(appointmentRepository).editStatus(12L, AppointmentStatus.CANCELLED, "Customer cancelled");
    }

    @Test
    public void updateAppoimentStatus_acceptsEveryEnumNameAndDescription() {
        Appointment appointment = new Appointment(12L, null, null, null, null, null);
        for (AppointmentStatus status : AppointmentStatus.values()) {
            appointmentManager.updateAppoimentStatus(appointment, status.name(), "note");
            appointmentManager.updateAppoimentStatus(appointment, status.getDescripcion(), "note");
            Mockito.verify(appointmentRepository, Mockito.times(2)).editStatus(12L, status, "note");
        }
    }

    @Test
    public void updateAppoimentStatus_rejectsInvalidStatus() {
        Appointment appointment = new Appointment(12L, null, null, null, null, null);

        AppointmentException exception = Assertions.assertThrows(
                AppointmentException.class,
                () -> appointmentManager.updateAppoimentStatus(appointment, "X", "Invalid status"));

        Assertions.assertEquals("Invalid appointment status", exception.getMessage());
        Assertions.assertThrows(AppointmentException.class,
                () -> appointmentManager.updateAppoimentStatus(appointment, "A", "note"));
        Assertions.assertThrows(AppointmentException.class,
                () -> appointmentManager.updateAppoimentStatus(appointment, null, "note"));
    }

    @Test
    public void updateAppoimentStatus_rejectsBlankNote() {
        Appointment appointment = new Appointment(12L, null, null, null, null, null);
        Assertions.assertThrows(AppointmentException.class,
                () -> appointmentManager.updateAppoimentStatus(appointment, "CREATED", " "));
        Mockito.verifyNoInteractions(appointmentRepository);
    }

    @Test
    public void updateAppointment_updatesEditableFieldsAndEndTime() {
        LocalDate appointmentDate = LocalDate.now().plusDays(1);
        Mockito.when(serviceRepository.getServiceInstanceById(1L))
                .thenReturn(Optional.of(new ServiceInstance(1L, "Employee", ServiceInstanceState.ACTIVE)));
        Mockito.when(serviceRepository.getDurationInMinutesByServiceInstanceId(1L))
                .thenReturn(Optional.of(45));
        Mockito.when(appointmentRepository.isAvailable(
                12L,
                appointmentDate,
                LocalTime.of(10, 30),
                1L))
                .thenReturn(true);
        Mockito.when(appointmentRepository.editAppointment(ArgumentMatchers.any(Appointment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Appointment updates = new Appointment(
                12L,
                appointmentDate,
                LocalTime.of(10, 30),
                null,
                1L,
                null);

        Appointment updated = appointmentManager.updateAppointment(updates);

        Assertions.assertEquals(Long.valueOf(12), updated.id());
        Assertions.assertEquals(appointmentDate, updated.date());
        Assertions.assertEquals(LocalTime.of(10, 30), updated.startTime());
        Assertions.assertEquals(LocalTime.of(11, 15), updated.endTime());
        Assertions.assertEquals(Long.valueOf(1), updated.serviceInstanceId());
        Assertions.assertNull(updated.customerId());
        Mockito.verify(appointmentRepository).editAppointment(ArgumentMatchers.argThat(
                appointment -> appointment.customerId() == null));
    }

    @Test
    public void updateAppointment_rejectsUnavailableSlot() {
        LocalDate appointmentDate = LocalDate.now().plusDays(1);
        Mockito.when(serviceRepository.getServiceInstanceById(1L))
                .thenReturn(Optional.of(new ServiceInstance(1L, "Employee", ServiceInstanceState.ACTIVE)));
        Mockito.when(serviceRepository.getDurationInMinutesByServiceInstanceId(1L))
                .thenReturn(Optional.of(30));
        Mockito.when(appointmentRepository.isAvailable(
                12L,
                appointmentDate,
                LocalTime.of(10, 30),
                1L))
                .thenReturn(false);

        Appointment updates = new Appointment(
                12L,
                appointmentDate,
                LocalTime.of(10, 30),
                null,
                1L,
                null);

        AppointmentException exception = Assertions.assertThrows(
                AppointmentException.class,
                () -> appointmentManager.updateAppointment(updates));

        Assertions.assertEquals("Appointment is not available", exception.getMessage());
        Mockito.verify(appointmentRepository, Mockito.never())
                .editAppointment(ArgumentMatchers.any(Appointment.class));
    }

    @Test
    public void updateAppointment_rejectsPastDate() {
        Appointment updates = new Appointment(
                12L,
                LocalDate.now().minusDays(1),
                LocalTime.of(10, 30),
                null,
                1L,
                null);

        AppointmentException exception = Assertions.assertThrows(
                AppointmentException.class,
                () -> appointmentManager.updateAppointment(updates));

        Assertions.assertEquals("Appointment date cannot be in the past", exception.getMessage());
        Mockito.verifyNoInteractions(appointmentRepository, serviceRepository);
    }

    //@Test
    public void existAppointmentInDateAndTime() {

        Mockito.when(
                appointmentRepository.isAvailable(
                        ArgumentMatchers.any(LocalDate.class),
                        ArgumentMatchers.any(LocalTime.class),
                        ArgumentMatchers.anyLong())
        ).thenReturn(Boolean.FALSE);
        
        Mockito.when(appointmentRepository.addAppointment(ArgumentMatchers.any(Appointment.class)))
                .thenReturn(new Appointment(null,LocalDate.now(),LocalTime.now(),LocalTime.now().plusHours(1),1L,1L));
        
        Appointment appointment = new Appointment(null,LocalDate.now(),LocalTime.now(),LocalTime.now().plusHours(1),1L,1L);
        
        AppointmentException assertThrows = Assertions.assertThrows(AppointmentException.class, ()->{
            appointmentManager.createAppointment(appointment);
        });
        
        // TODO review the generated test code and remove the default call to fail.
        
        Assertions.assertEquals("Appointment is not available",assertThrows.getMessage());
    }
    
}
