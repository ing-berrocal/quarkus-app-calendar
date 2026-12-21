package com.calendario.app.controller;

import java.net.URI;
import java.util.List;

import com.calendario.app.model.ServiceAvailabilityRule;
import com.calendario.app.model.request.ServiceAvailabilityRuleRequest;
import com.calendario.app.service.ServiceAvailabilityRuleManager;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/service/{serviceId}/availability-rules")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RequestScoped
public class ServiceAvailabilityRuleAPI {

    @Inject
    private ServiceAvailabilityRuleManager ruleManager;

    @GET
    public List<ServiceAvailabilityRule> getRules(@PathParam("serviceId") Long serviceId) {
        return ruleManager.findByServiceId(serviceId);
    }

    @POST
    public Response createRule(
            @PathParam("serviceId") Long serviceId,
            @Valid ServiceAvailabilityRuleRequest request) {
        ServiceAvailabilityRule created = ruleManager.create(serviceId, request);
        URI location = URI.create("/service/" + serviceId + "/availability-rules/" + created.id());
        return Response.created(location).entity(created).build();
    }

    @PUT
    @Path("/{ruleId}")
    public ServiceAvailabilityRule updateRule(
            @PathParam("serviceId") Long serviceId,
            @PathParam("ruleId") Long ruleId,
            @Valid ServiceAvailabilityRuleRequest request) {
        return ruleManager.update(serviceId, ruleId, request);
    }

    @DELETE
    @Path("/{ruleId}")
    public Response deleteRule(
            @PathParam("serviceId") Long serviceId,
            @PathParam("ruleId") Long ruleId) {
        ruleManager.delete(serviceId, ruleId);
        return Response.noContent().build();
    }
}
