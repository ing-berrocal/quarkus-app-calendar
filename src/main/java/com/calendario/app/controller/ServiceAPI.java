/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.calendario.app.controller;

import java.util.List;

import org.eclipse.microprofile.jwt.JsonWebToken;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.calendario.app.model.Service;
import com.calendario.app.model.request.ServiceRequest;
import com.calendario.app.model.request.ServiceStatusRequest;
import com.calendario.app.model.request.ServiceInstanceRequest;
import com.calendario.app.service.ServiceManager;
import com.calendario.domain.model.ServiceInstance;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.UriInfo;

/**
 *
 * @author ITPB-RH
 */
//@Authenticated
@Path("/service/{tenantId}")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RequestScoped
public class ServiceAPI {

    private static final Logger logger = LoggerFactory.getLogger(ServiceAPI.class);

    @Inject
    JsonWebToken jwt;

    @PathParam("tenantId")
    String tenantId;

    @Context
    UriInfo uriInfo;

    private final ServiceManager serviceManager;

    public ServiceAPI(ServiceManager serviceManager, JsonWebToken jwt) {
        this.serviceManager = serviceManager;
        this.jwt = jwt;
    }

    @GET
    // @RolesAllowed({ "User", "Admin" })
    public List<Service> getAllServices() {
        logger.info("Fetching all services: {}", jwt.getSubject());
        return serviceManager.findAll(tenantId);
    }

    @GET
    @Path("/instance")
    public List<ServiceInstance> getServices(@QueryParam("service-id") Long serviceId) {
        return serviceManager.findByServiceId(tenantId, serviceId);
    }

    @PUT
    @Path("/instance/{id}")
    public Response editServiceInstance(@PathParam("id") Long id,
            @Valid ServiceInstanceRequest request) {
        return serviceManager.editServiceInstance(tenantId, id, request.getEmployeeId(), request.getState())
                .map(instance -> Response.ok(instance).build())
                .orElse(Response.status(Response.Status.NOT_FOUND).build());
    }

    @POST
    @Path("/instance")
    public Response addServiceInstance(
            @Valid ServiceInstanceRequest request) {
        if (request.getServiceId() == null) {
            return Response.status(Response.Status.BAD_REQUEST).build();
        }

        return serviceManager.addServiceInstance(
                        tenantId, request.getServiceId(), request.getEmployeeId(), request.getState())
                .map(instance -> Response.created(
                        uriInfo.getAbsolutePathBuilder().path(instance.serviceInstanceId().toString()).build())
                        .entity(instance).build())
                .orElse(Response.status(Response.Status.NOT_FOUND).build());
    }

    @DELETE
    @Path("/instance/{id}")
    public Response deleteServiceInstance(@PathParam("id") Long id) {
        if (serviceManager.deleteServiceInstance(tenantId, id)) {
            return Response.noContent().build();
        }
        return Response.status(Response.Status.NOT_FOUND).build();
    }

    @GET
    @Path("/by/{id}")
    public Response getServicesById(@PathParam("id") Long serviceId) {
        return Response.ok(serviceManager.findById(tenantId, serviceId)).build();
    }

    @POST
    public Response addService(@Valid ServiceRequest serviceRequest) {

        var serviceParam = new Service(null,
                serviceRequest.getCode(),
                serviceRequest.getTitle(),
                serviceRequest.getDescription(),
                serviceRequest.getDurationInMinute(),
                serviceRequest.getServiceConcurrency(),
                Boolean.TRUE);

        var created = serviceManager.persist(tenantId, serviceParam);

        return Response.created(uriInfo.getAbsolutePathBuilder().path("by")
                .path(created.serviceId().toString()).build()).entity(created).build();
    }

    @PUT
    @Path("/edit/{id}")
    public Response editServices(@PathParam("id") Long id,
            @Valid ServiceRequest serviceRequest) {
                
        var serviceParam = new Service(id,
                serviceRequest.getCode(),
                serviceRequest.getTitle(),
                serviceRequest.getDescription(),
                serviceRequest.getDurationInMinute(),
                serviceRequest.getServiceConcurrency(),
                Boolean.TRUE);


        serviceManager.editService(tenantId, serviceParam);

        return Response.ok().build();
    }

    @PUT
    @Path("/status/{id}")
    public Response editStatus(@PathParam("id") Long id,
            @Valid ServiceStatusRequest statusRequest) {
        serviceManager.changeState(tenantId, id, statusRequest.getState());
        return Response.ok().build();
    }
}
