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

import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;

import jakarta.annotation.security.PermitAll;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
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
        Optional<Long> queryService,
        @QueryParam("tenant")
        @Size(max = 10)
        String tenant) {
        return appointmentManager.getAppointment(queryDate, queryService, tenant);
    }

    public List<AppointmentView> getAppointments(LocalDate queryDate, Optional<Long> queryService) {
        return getAppointments(queryDate, queryService, null);
    }

    @GET
    @Path("/{tenant}")
    public List<AppointmentView> getAppointmentsForTenant(
            @PathParam("tenant") @Size(max = 10) String tenant,
            @QueryParam("queryDate") LocalDate queryDate,
            @QueryParam("queryService") Optional<Long> queryService) {
        return appointmentManager.getAppointment(queryDate, queryService, tenant);
    }

    @GET
    @Path("/schedule")
    public List<AppointmentView> getCalendarAppointments( 
        @QueryParam("queryDate")
        LocalDate queryDate,
        @QueryParam("tenant")
        @Size(max = 10)
        String tenant) {
        
            LocalDate initDate = queryDate.plusDays(-15);
            LocalDate endDate = queryDate.plusDays(15);
            
        return appointmentManager.getRangeAppointment(initDate, endDate, tenant);
    }

    public List<AppointmentView> getCalendarAppointments(LocalDate queryDate) {
        return getCalendarAppointments(queryDate, null);
    }

    @GET
    @Path("/{tenant}/schedule")
    public List<AppointmentView> getCalendarAppointmentsForTenant(
            @PathParam("tenant") @Size(max = 10) String tenant,
            @QueryParam("queryDate") LocalDate queryDate) {
        LocalDate initDate = queryDate.minusDays(15);
        LocalDate endDate = queryDate.plusDays(15);
        return appointmentManager.getRangeAppointment(initDate, endDate, tenant);
    }

    @POST
    @Path("/add")
    @APIResponse(responseCode = "201", description = "Appointment created",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = Appointment.class)))
    public Response addAppointment(@Valid AppointmentRequest appointmentRequest) {
        return addAppointment(appointmentRequest, appointmentRequest.getTenant());
    }

    private Response addAppointment(AppointmentRequest appointmentRequest, String tenant) {
        Appointment appointment = new Appointment(null,
        appointmentRequest.getRequestDate(), 
        appointmentRequest.getRequestTime(),
        appointmentRequest.getRequestTimeEnd(),
        appointmentRequest.getServiceId(),
        appointmentRequest.getEmployeeId(),
        appointmentRequest.getCustomerId(),
        tenant,
        null);

        Appointment createdAppointment = appointmentManager.createAppointment(appointment);

        return Response.status(Response.Status.CREATED).entity(createdAppointment).build();
    }

    @POST
    @Path("/{tenant}/add")
    @APIResponse(responseCode = "201", description = "Appointment created",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = Appointment.class)))
    public Response addAppointmentForTenant(
            @PathParam("tenant") @Size(max = 10) String tenant,
            @Valid AppointmentRequest appointmentRequest) {
        return addAppointment(appointmentRequest, tenant);
    }

    @POST
    @Path("/add-with-time-range")
    @APIResponse(responseCode = "201", description = "Appointment created",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = Appointment.class)))
    public Response addAppointmentWithTimeRange(@Valid AppointmentRequest appointmentRequest) {
        return addAppointmentWithTimeRange(appointmentRequest, appointmentRequest.getTenant());
    }

    private Response addAppointmentWithTimeRange(AppointmentRequest appointmentRequest, String tenant) {
        Appointment appointment = new Appointment(null,
        appointmentRequest.getRequestDate(), 
        appointmentRequest.getRequestTime(),
        appointmentRequest.getRequestTimeEnd(),
        appointmentRequest.getServiceId(),
        appointmentRequest.getEmployeeId(),
        appointmentRequest.getCustomerId(),
        tenant,
        null);

        Appointment createdAppointment = appointmentManager.createAppointment(appointment);

        return Response.status(Response.Status.CREATED).entity(createdAppointment).build();
    }

    @POST
    @Path("/{tenant}/add-with-time-range")
    @APIResponse(responseCode = "201", description = "Appointment created",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = Appointment.class)))
    public Response addAppointmentWithTimeRangeForTenant(
            @PathParam("tenant") @Size(max = 10) String tenant,
            @Valid AppointmentRequest appointmentRequest) {
        return addAppointmentWithTimeRange(appointmentRequest, tenant);
    }

    @PUT
    @Path("/edit/{id}")
    @APIResponse(responseCode = "200", description = "Appointment updated",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = Appointment.class)))
    public Response editAppointment(@PathParam("id") Long id,
            @Valid AppointmentRequest appointmentRequest) {
        return editAppointment(id, appointmentRequest, appointmentRequest.getTenant());
    }

    private Response editAppointment(Long id, AppointmentRequest appointmentRequest, String tenant) {
        Appointment appointment = new Appointment(id,
        appointmentRequest.getRequestDate(), 
        appointmentRequest.getRequestTime(),
        appointmentRequest.getRequestTimeEnd(),
        appointmentRequest.getServiceId(),
        appointmentRequest.getEmployeeId(),
        null,
        tenant,
        null);

        Appointment updatedAppointment = appointmentManager.updateAppointment(appointment);

        return Response.ok(updatedAppointment).build();
    }

    @PUT
    @Path("/{tenant}/edit/{id}")
    @APIResponse(responseCode = "200", description = "Appointment updated",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = Appointment.class)))
    public Response editAppointmentForTenant(
            @PathParam("tenant") @Size(max = 10) String tenant,
            @PathParam("id") Long id,
            @Valid AppointmentRequest appointmentRequest) {
        return editAppointment(id, appointmentRequest, tenant);
    }

    @PUT
    @Path("/edit-status")
    @APIResponse(responseCode = "200", description = "Appointment status updated",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = Appointment.class)))
    public Response editAppointmentStatus(@Valid AppointmentStatusRequest appointmentRequest) {
        return editAppointmentStatus(appointmentRequest, appointmentRequest.getTenant());
    }

    private Response editAppointmentStatus(AppointmentStatusRequest appointmentRequest, String tenant) {
        Appointment appointment = new Appointment(appointmentRequest.getAppointmentId(), null, null, null,
                null, null, null, tenant, null);

        Appointment updatedAppointment = appointmentManager.updateAppoimentStatus(
                appointment,
                appointmentRequest.getStatus(),
                appointmentRequest.getNote());

        return Response.ok(updatedAppointment).build();
    }

    @PUT
    @Path("/{tenant}/edit-status")
    @APIResponse(responseCode = "200", description = "Appointment status updated",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = Appointment.class)))
    public Response editAppointmentStatusForTenant(
            @PathParam("tenant") @Size(max = 10) String tenant,
            @Valid AppointmentStatusRequest appointmentRequest) {
        return editAppointmentStatus(appointmentRequest, tenant);
    }
}
