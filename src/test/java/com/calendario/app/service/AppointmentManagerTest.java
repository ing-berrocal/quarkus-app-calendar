/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/UnitTests/JUnit5TestClass.java to edit this template
 */
package com.calendario.app.service;

import com.calendario.app.exception.AppointmentException;
import com.calendario.app.model.Appointment;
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
    
    @BeforeAll
    public static void setUpClass() {
    }
    
    @AfterAll
    public static void tearDownClass() {
    }
    
    @BeforeEach
    public void setUp() {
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
                .thenReturn(Optional.of(new ServiceInstance(1L, "Employee", true)));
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
    public void updateAppointment_editsStatusAndIncludesNote() {
        Appointment appointment = new Appointment(12L, null, null, null, null, null);
        Mockito.when(appointmentRepository.editStatus(12L, "C", "Customer cancelled"))
                .thenReturn(appointment);

        Appointment updated = appointmentManager.updateAppointment(
                appointment, " c ", " Customer cancelled ");

        Assertions.assertEquals(Long.valueOf(12), updated.id());
        Mockito.verify(appointmentRepository).editStatus(12L, "C", "Customer cancelled");
    }

    @Test
    public void updateAppointment_rejectsInvalidStatus() {
        Appointment appointment = new Appointment(12L, null, null, null, null, null);

        AppointmentException exception = Assertions.assertThrows(
                AppointmentException.class,
                () -> appointmentManager.updateAppointment(appointment, "X", "Invalid status"));

        Assertions.assertEquals("Invalid appointment status", exception.getMessage());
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
