/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/UnitTests/JUnit5TestClass.java to edit this template
 */
package com.calendario.app.service;

import com.calendario.app.exception.AppointmentException;
import com.calendario.app.model.Appointment;
import com.calendario.app.model.AppointmentStatus;
import com.calendario.app.model.Customer;
import com.calendario.app.model.Service;
import com.calendario.persistence.appointment.AppointmentRepository;
import com.calendario.persistence.customer.CustomerRepositoryImpl;
import com.calendario.persistence.employee.EmployeeRepository;
import com.calendario.persistence.employee.EmployeeEntity;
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

    @InjectMock
    EmployeeRepository employeeRepository;

    @InjectMock
    CustomerRepositoryImpl customerRepository;
    
    @BeforeAll
    public static void setUpClass() {
    }
    
    @AfterAll
    public static void tearDownClass() {
    }
    
    @BeforeEach
    public void setUp() {
        Mockito.when(availabilityRuleManager.isAvailable(
                ArgumentMatchers.nullable(Long.class),
                ArgumentMatchers.any(LocalDate.class),
                ArgumentMatchers.any(LocalTime.class),
                ArgumentMatchers.any(LocalTime.class)))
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
                null,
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
                null,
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
                .thenReturn(new Appointment(null,LocalDate.now(),LocalTime.now(),LocalTime.now().plusHours(1),1L,null,1L));
        
        Appointment appointment = new Appointment(null,LocalDate.now(),LocalTime.now(),LocalTime.now().plusHours(1),1L,null,1L);
        
        Assertions.assertDoesNotThrow(()->{        
            appointmentManager.createAppointment(appointment);

        });
    }
    
    @Test
    public void createAppointment_setsEndTimeFromServiceDuration() {
        Mockito.when(serviceRepository.getServiceById(1L))
                .thenReturn(Optional.of(new Service(1L, "Service", "Description", 30, 1)));
        Mockito.when(appointmentRepository.isAvailable(
                ArgumentMatchers.isNull(),
                ArgumentMatchers.any(LocalDate.class),
                ArgumentMatchers.any(LocalTime.class),
                ArgumentMatchers.eq(1L), ArgumentMatchers.isNull()))
                .thenReturn(true);
        Mockito.when(appointmentRepository.addAppointment(ArgumentMatchers.any(Appointment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Appointment appointment = new Appointment(
                null,
                LocalDate.now(),
                LocalTime.of(10, 0),
                null,
                1L,
                null,
                null);

        Appointment created = appointmentManager.createAppointment(appointment);

        Assertions.assertEquals(LocalTime.of(10, 30), created.endTime());
    }

    @Test
    public void createAppointment_acceptsNoServiceAndEmployeeWithExplicitEnd() {
        Appointment appointment = new Appointment(null, LocalDate.now(), LocalTime.of(10, 0),
                LocalTime.of(10, 30), null, null, null);
        Mockito.when(appointmentRepository.isAvailable(null, appointment.date(), appointment.startTime(), null, null))
                .thenReturn(true);
        Mockito.when(appointmentRepository.addAppointment(ArgumentMatchers.any(Appointment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        assertEquals(appointment, appointmentManager.createAppointment(appointment));
        Mockito.verify(availabilityRuleManager).isAvailable(null, appointment.date(),
                appointment.startTime(), appointment.endTime());
    }

    @Test
    public void createAppointment_rejectsMissingEndWithoutService() {
        Appointment appointment = new Appointment(null, LocalDate.now(), LocalTime.of(10, 0),
                null, null, null, null);
        assertEquals("Appointment end time is required without a service",
                assertThrows(AppointmentException.class,
                        () -> appointmentManager.createAppointment(appointment)).getMessage());
    }

    @Test
    public void createAppointment_validatesEmployeeIndependentlyOfService() {
        Appointment appointment = new Appointment(null, LocalDate.now(), LocalTime.of(10, 0),
                LocalTime.of(10, 30), null, 2L, null);
        assertEquals("Employee doesn't exist",
                assertThrows(AppointmentException.class,
                        () -> appointmentManager.createAppointment(appointment)).getMessage());
        Mockito.when(employeeRepository.findByIdOptional(2L)).thenReturn(Optional.of(new EmployeeEntity()));
        Mockito.when(appointmentRepository.isAvailable(null, appointment.date(), appointment.startTime(), null, 2L))
                .thenReturn(true);
        Mockito.when(appointmentRepository.addAppointment(ArgumentMatchers.any(Appointment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        assertEquals(appointment, appointmentManager.createAppointment(appointment));
    }

    @Test
    public void createAppointment_acceptsExistingServiceAndEmployeeWithoutInstance() {
        Appointment appointment = new Appointment(null, LocalDate.now(), LocalTime.of(10, 0),
                LocalTime.of(10, 30), 1L, 2L, null);
        Mockito.when(serviceRepository.getServiceById(1L))
                .thenReturn(Optional.of(new Service(1L, "Service", "Description", 30, 1)));
        Mockito.when(employeeRepository.findByIdOptional(2L)).thenReturn(Optional.of(new EmployeeEntity()));
        Mockito.when(appointmentRepository.isAvailable(null, appointment.date(), appointment.startTime(), 1L, 2L))
                .thenReturn(true);
        Mockito.when(appointmentRepository.addAppointment(ArgumentMatchers.any(Appointment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        assertEquals(appointment, appointmentManager.createAppointment(appointment));
        Mockito.verify(serviceRepository, Mockito.never()).getServiceInstanceById(ArgumentMatchers.anyLong());
    }

    @Test
    public void createAppointment_validatesRelatedRecordsWithinTenant() {
        LocalDate date = LocalDate.now();
        Appointment appointment = new Appointment(null, date, LocalTime.of(10, 0),
                LocalTime.of(10, 30), 1L, 2L, 3L, "tenant-a", null);
        Customer customer = new Customer();
        customer.setTenant("tenant-a");
        Mockito.when(serviceRepository.getServiceById("tenant-a", 1L))
                .thenReturn(Optional.of(new Service(1L, "Service", "Description", 30, 1)));
        Mockito.when(employeeRepository.count("id = ?1 and tenant = ?2", 2L, "tenant-a")).thenReturn(1L);
        Mockito.when(customerRepository.findById(3L, "tenant-a")).thenReturn(Optional.of(customer));
        Mockito.when(appointmentRepository.isAvailable(null, date, LocalTime.of(10, 0), 1L, 2L, "tenant-a"))
                .thenReturn(true);
        Mockito.when(availabilityRuleManager.isAvailable(
                "tenant-a", 1L, date, LocalTime.of(10, 0), LocalTime.of(10, 30))).thenReturn(true);
        Mockito.when(appointmentRepository.addAppointment(ArgumentMatchers.any(Appointment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        appointmentManager.createAppointment(appointment);

        Mockito.verify(serviceRepository).getServiceById("tenant-a", 1L);
        Mockito.verify(employeeRepository).count("id = ?1 and tenant = ?2", 2L, "tenant-a");
        Mockito.verify(customerRepository).findById(3L, "tenant-a");
        Mockito.verify(appointmentRepository).addAppointment(ArgumentMatchers.argThat(
                saved -> "tenant-a".equals(saved.tenant())));
    }

    @Test
    public void createAppointment_rejectsTimeBlockedByAvailabilityRule() {
        Mockito.when(serviceRepository.getServiceById(1L))
                .thenReturn(Optional.of(new Service(1L, "Service", "Description", 30, 1)));
        Mockito.when(appointmentRepository.isAvailable(
                ArgumentMatchers.isNull(),
                ArgumentMatchers.any(LocalDate.class),
                ArgumentMatchers.any(LocalTime.class),
                ArgumentMatchers.eq(1L), ArgumentMatchers.isNull()))
                .thenReturn(true);
        Mockito.when(availabilityRuleManager.isAvailable(
                ArgumentMatchers.eq(1L),
                ArgumentMatchers.any(LocalDate.class),
                ArgumentMatchers.any(LocalTime.class),
                ArgumentMatchers.any(LocalTime.class)))
                .thenReturn(false);

        Appointment appointment = new Appointment(
                null,
                LocalDate.now(),
                LocalTime.of(10, 0),
                LocalTime.of(10, 30),
                1L,
                null,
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
        Appointment appointment = new Appointment(12L, null, null, null, null, null, null);
        Mockito.when(appointmentRepository.editStatus(12L, AppointmentStatus.CANCELLED, "Customer cancelled"))
                .thenReturn(appointment);

        Appointment updated = appointmentManager.updateAppoimentStatus(
                appointment, " cancelled ", " Customer cancelled ");

        Assertions.assertEquals(Long.valueOf(12), updated.id());
        Mockito.verify(appointmentRepository).editStatus(12L, AppointmentStatus.CANCELLED, "Customer cancelled");
    }

    @Test
    public void updateAppoimentStatus_acceptsEveryEnumNameAndDescription() {
        Appointment appointment = new Appointment(12L, null, null, null, null, null, null);
        for (AppointmentStatus status : AppointmentStatus.values()) {
            appointmentManager.updateAppoimentStatus(appointment, status.name(), "note");
            appointmentManager.updateAppoimentStatus(appointment, status.getDescripcion(), "note");
            Mockito.verify(appointmentRepository, Mockito.times(2)).editStatus(12L, status, "note");
        }
    }

    @Test
    public void updateAppoimentStatus_rejectsInvalidStatus() {
        Appointment appointment = new Appointment(12L, null, null, null, null, null, null);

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
        Appointment appointment = new Appointment(12L, null, null, null, null, null, null);
        Assertions.assertThrows(AppointmentException.class,
                () -> appointmentManager.updateAppoimentStatus(appointment, "CREATED", " "));
        Mockito.verifyNoInteractions(appointmentRepository);
    }

    @Test
    public void updateAppointment_updatesEditableFieldsAndEndTime() {
        LocalDate appointmentDate = LocalDate.now().plusDays(1);
        Mockito.when(serviceRepository.getServiceById(1L))
                .thenReturn(Optional.of(new Service(1L, "Service", "Description", 45, 1)));
        Mockito.when(appointmentRepository.isAvailable(
                12L,
                appointmentDate,
                LocalTime.of(10, 30),
                1L, null))
                .thenReturn(true);
        Mockito.when(appointmentRepository.editAppointment(ArgumentMatchers.any(Appointment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Appointment updates = new Appointment(
                12L,
                appointmentDate,
                LocalTime.of(10, 30),
                null,
                1L,
                null,
                null);

        Appointment updated = appointmentManager.updateAppointment(updates);

        Assertions.assertEquals(Long.valueOf(12), updated.id());
        Assertions.assertEquals(appointmentDate, updated.date());
        Assertions.assertEquals(LocalTime.of(10, 30), updated.startTime());
        Assertions.assertEquals(LocalTime.of(11, 15), updated.endTime());
        Assertions.assertEquals(Long.valueOf(1), updated.serviceId());
        Assertions.assertNull(updated.customerId());
        Mockito.verify(appointmentRepository).editAppointment(ArgumentMatchers.argThat(
                appointment -> appointment.customerId() == null));
    }

    @Test
    public void updateAppointment_rejectsUnavailableSlot() {
        LocalDate appointmentDate = LocalDate.now().plusDays(1);
        Mockito.when(serviceRepository.getServiceById(1L))
                .thenReturn(Optional.of(new Service(1L, "Service", "Description", 30, 1)));
        Mockito.when(appointmentRepository.isAvailable(
                12L,
                appointmentDate,
                LocalTime.of(10, 30),
                1L, null))
                .thenReturn(false);

        Appointment updates = new Appointment(
                12L,
                appointmentDate,
                LocalTime.of(10, 30),
                null,
                1L,
                null,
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
                null,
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
                .thenReturn(new Appointment(null,LocalDate.now(),LocalTime.now(),LocalTime.now().plusHours(1),1L,null,1L));
        
        Appointment appointment = new Appointment(null,LocalDate.now(),LocalTime.now(),LocalTime.now().plusHours(1),1L,null,1L);
        
        AppointmentException assertThrows = Assertions.assertThrows(AppointmentException.class, ()->{
            appointmentManager.createAppointment(appointment);
        });
        
        // TODO review the generated test code and remove the default call to fail.
        
        Assertions.assertEquals("Appointment is not available",assertThrows.getMessage());
    }
    
}
