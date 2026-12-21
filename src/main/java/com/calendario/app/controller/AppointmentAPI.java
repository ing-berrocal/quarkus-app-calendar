/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.calendario.app.controller;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import com.calendario.app.model.Appointment;
import com.calendario.app.model.AppointmentView;
import com.calendario.app.model.request.AppointmentRequest;
import com.calendario.app.model.request.AppointmentStatusRequest;
import com.calendario.app.service.AppointmentManager;

import jakarta.annotation.security.PermitAll;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

/**
 *
 * @author ITPB-RH
 */
//@Authenticated
@Path("/appointment")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AppointmentAPI {
    
    @Inject
    private AppointmentManager appointmentManager;
    
    @GET
    @PermitAll 
    public List<AppointmentView> getAppointments( 
        @QueryParam("queryDate")
        LocalDate queryDate,
        @QueryParam("queryService")
        Optional<Long> queryService) {
        return appointmentManager.getAppointment(queryDate,queryService);
    }

    @GET
    @Path("/schedule")
    public List<AppointmentView> getCalendarAppointments( 
        @QueryParam("queryDate")
        LocalDate queryDate) {
        
            LocalDate initDate = queryDate.plusDays(-15);
            LocalDate endDate = queryDate.plusDays(15);
            
        return appointmentManager.getRangeAppointment(initDate,endDate);
    }

    @POST
    @Path("/add")
    public Response addAppointment(@Valid AppointmentRequest appointmentRequest) {

        Appointment appointment = new Appointment(0L, 
        appointmentRequest.getRequestDate(), 
        appointmentRequest.getRequestTime(),
        appointmentRequest.getRequestTimeEnd(),
        appointmentRequest.getServiceInstanceId(),
        appointmentRequest.getCustomerId()); 

        Appointment createdAppointment = appointmentManager.createAppointment(appointment);

        return Response.status(Response.Status.CREATED).entity(createdAppointment).build();
    }

    @POST
    @Path("/add-with-time-range")
    public Response addAppointmentWithTimeRange(@Valid AppointmentRequest appointmentRequest) {

        Appointment appointment = new Appointment(0L, 
        appointmentRequest.getRequestDate(), 
        appointmentRequest.getRequestTime(),
        appointmentRequest.getRequestTimeEnd(),
        appointmentRequest.getServiceInstanceId(),
        appointmentRequest.getCustomerId()); 

        Appointment createdAppointment = appointmentManager.createAppointment(appointment);

        return Response.status(Response.Status.CREATED).entity(createdAppointment).build();
    }

    @PUT
    @Path("/edit/{id}")
    public Response editAppointment(@PathParam("id") Long id,
            @Valid AppointmentRequest appointmentRequest) {

        Appointment appointment = new Appointment(id,
        appointmentRequest.getRequestDate(), 
        appointmentRequest.getRequestTime(),
        null,
        appointmentRequest.getServiceInstanceId(),
        null);

        Appointment updatedAppointment = appointmentManager.updateAppointment(appointment);

        return Response.ok(updatedAppointment).build();
    }

    @PUT
    @Path("/edit-status")
    public Response editAppointmentStatus(@Valid AppointmentStatusRequest appointmentRequest) {

        Appointment appointment = new Appointment(appointmentRequest.getAppointmentId(),null,null,null,null,null);

        Appointment updatedAppointment = appointmentManager.updateAppoimentStatus(
                appointment,
                appointmentRequest.getStatus(),
                appointmentRequest.getNote());

        return Response.ok(updatedAppointment).build();
    }
}
