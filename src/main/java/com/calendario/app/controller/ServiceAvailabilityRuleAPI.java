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
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.UriInfo;

@Path("/service/{tenantId}/{serviceId}/availability-rules")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RequestScoped
public class ServiceAvailabilityRuleAPI {

    @Inject
    private ServiceAvailabilityRuleManager ruleManager;

    @PathParam("tenantId")
    String tenantId;

    @Context
    UriInfo uriInfo;

    @GET
    public List<ServiceAvailabilityRule> getRules(@PathParam("serviceId") Long serviceId) {
        return ruleManager.findByServiceId(tenantId, serviceId);
    }

    @POST
    public Response createRule(
            @PathParam("serviceId") Long serviceId,
            @Valid ServiceAvailabilityRuleRequest request) {
        ServiceAvailabilityRule created = ruleManager.create(tenantId, serviceId, request);
        URI location = uriInfo.getAbsolutePathBuilder().path(created.id().toString()).build();
        return Response.created(location).entity(created).build();
    }

    @PUT
    @Path("/{ruleId}")
    public ServiceAvailabilityRule updateRule(
            @PathParam("serviceId") Long serviceId,
            @PathParam("ruleId") Long ruleId,
            @Valid ServiceAvailabilityRuleRequest request) {
        return ruleManager.update(tenantId, serviceId, ruleId, request);
    }

    @DELETE
    @Path("/{ruleId}")
    public Response deleteRule(
            @PathParam("serviceId") Long serviceId,
            @PathParam("ruleId") Long ruleId) {
        ruleManager.delete(tenantId, serviceId, ruleId);
        return Response.noContent().build();
    }
}
