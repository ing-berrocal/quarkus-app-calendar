package com.calendario.app.controller;

import java.net.URI;
import java.util.List;

import com.calendario.app.model.ServiceAvailabilityRule;
import com.calendario.app.model.request.ServiceAvailabilityRuleRequest;
import com.calendario.app.service.ServiceAvailabilityRuleManager;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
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

@Path("/availability-rules/global")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RequestScoped
public class GlobalAvailabilityRuleAPI {

    @Inject
    private ServiceAvailabilityRuleManager ruleManager;

    @GET
    public List<ServiceAvailabilityRule> getRules() {
        return ruleManager.findGlobalRules();
    }

    @GET
    @Path("/{tenant}")
    public List<ServiceAvailabilityRule> getRulesForTenant(
            @PathParam("tenant") @Size(max = 10) String tenant) {
        return ruleManager.findGlobalRules(tenant);
    }

    @POST
    public Response createRule(@Valid ServiceAvailabilityRuleRequest request) {
        return createRule(null, request);
    }

    private Response createRule(String tenant, ServiceAvailabilityRuleRequest request) {
        ServiceAvailabilityRule created = tenant == null
                ? ruleManager.createGlobal(request)
                : ruleManager.createGlobal(tenant, request);
        URI location = URI.create("/availability-rules/global/"
                + (tenant == null ? "" : tenant + "/") + created.id());
        return Response.created(location).entity(created).build();
    }

    @POST
    @Path("/{tenant}")
    public Response createRuleForTenant(
            @PathParam("tenant") @Size(max = 10) String tenant,
            @Valid ServiceAvailabilityRuleRequest request) {
        return createRule(tenant, request);
    }

    @PUT
    @Path("/{ruleId}")
    public ServiceAvailabilityRule updateRule(
            @PathParam("ruleId") Long ruleId,
            @Valid ServiceAvailabilityRuleRequest request) {
        return ruleManager.updateGlobal(ruleId, request);
    }

    @PUT
    @Path("/{tenant}/{ruleId}")
    public ServiceAvailabilityRule updateRuleForTenant(
            @PathParam("tenant") @Size(max = 10) String tenant,
            @PathParam("ruleId") Long ruleId,
            @Valid ServiceAvailabilityRuleRequest request) {
        return ruleManager.updateGlobal(tenant, ruleId, request);
    }

    @DELETE
    @Path("/{ruleId}")
    public Response deleteRule(@PathParam("ruleId") Long ruleId) {
        ruleManager.deleteGlobal(ruleId);
        return Response.noContent().build();
    }

    @DELETE
    @Path("/{tenant}/{ruleId}")
    public Response deleteRuleForTenant(
            @PathParam("tenant") @Size(max = 10) String tenant,
            @PathParam("ruleId") Long ruleId) {
        ruleManager.deleteGlobal(tenant, ruleId);
        return Response.noContent().build();
    }
}
