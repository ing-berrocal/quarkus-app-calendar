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

    @POST
    public Response createRule(@Valid ServiceAvailabilityRuleRequest request) {
        ServiceAvailabilityRule created = ruleManager.createGlobal(request);
        URI location = URI.create("/availability-rules/global/" + created.id());
        return Response.created(location).entity(created).build();
    }

    @PUT
    @Path("/{ruleId}")
    public ServiceAvailabilityRule updateRule(
            @PathParam("ruleId") Long ruleId,
            @Valid ServiceAvailabilityRuleRequest request) {
        return ruleManager.updateGlobal(ruleId, request);
    }

    @DELETE
    @Path("/{ruleId}")
    public Response deleteRule(@PathParam("ruleId") Long ruleId) {
        ruleManager.deleteGlobal(ruleId);
        return Response.noContent().build();
    }
}
