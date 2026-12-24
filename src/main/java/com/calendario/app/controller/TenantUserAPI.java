package com.calendario.app.controller;

import java.util.List;

import com.calendario.app.model.TenantUser;
import com.calendario.app.model.request.TenantUserRequest;
import com.calendario.app.service.TenantUserManager;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.core.Response;

@Path("/tenant-users")
public class TenantUserAPI {
    private final TenantUserManager manager;

    public TenantUserAPI(TenantUserManager manager) {
        this.manager = manager;
    }

    @GET
    public List<TenantUser> list() {
        return manager.findAll();
    }

    @GET
    @Path("/{tenant}")
    public List<TenantUser> listByTenant(@PathParam("tenant") String tenant) {
        return manager.findByTenant(tenant);
    }

    @GET
    @Path("/{tenant}/{userId}")
    public Response get(@PathParam("tenant") String tenant,
                        @PathParam("userId") String userId) {
        return manager.findById(tenant, userId)
                .map(membership -> Response.ok(membership).build())
                .orElseGet(() -> Response.status(Response.Status.NOT_FOUND).build());
    }

    @POST
    public Response create(@NotNull @Valid TenantUserRequest request) {
        TenantUser created = manager.create(toModel(request));
        return Response.status(Response.Status.CREATED).entity(created).build();
    }

    @PUT
    @Path("/{tenant}/{userId}")
    public Response update(@PathParam("tenant") String tenant,
                           @PathParam("userId") String userId,
                           @NotNull @Valid TenantUserRequest request) {
        if (!tenant.equals(request.tenant()) || !userId.equals(request.userId())) {
            return Response.status(Response.Status.CONFLICT).build();
        }
        return manager.update(tenant, userId, toModel(request))
                .map(membership -> Response.ok(membership).build())
                .orElseGet(() -> Response.status(Response.Status.NOT_FOUND).build());
    }

    @DELETE
    @Path("/{tenant}/{userId}")
    public Response delete(@PathParam("tenant") String tenant,
                           @PathParam("userId") String userId) {
        return manager.delete(tenant, userId)
                ? Response.noContent().build()
                : Response.status(Response.Status.NOT_FOUND).build();
    }

    private TenantUser toModel(TenantUserRequest request) {
        return new TenantUser(request.tenant(), request.userId(), request.email());
    }
}
