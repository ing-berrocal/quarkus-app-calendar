package com.calendario.app.controller;

import java.util.List;

import com.calendario.app.model.TenantUser;
import com.calendario.app.model.request.TenantUserRequest;
import com.calendario.app.service.TenantUserManager;

import io.smallrye.jwt.auth.principal.JWTParser;
import io.smallrye.jwt.auth.principal.ParseException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.core.Response;

@Path("/tenant-users")
public class TenantUserAPI {
    private final TenantUserManager manager;
    private final JWTParser jwtParser;

    public TenantUserAPI(TenantUserManager manager, JWTParser jwtParser) {
        this.manager = manager;
        this.jwtParser = jwtParser;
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
    @Path("/users/me/tenants")
    public Response listForCurrentUser(@HeaderParam("Authorization") String authorization) {
        if (authorization == null || !authorization.regionMatches(true, 0, "Bearer ", 0, 7)
                || authorization.substring(7).isBlank()) {
            return Response.status(Response.Status.UNAUTHORIZED).build();
        }
        try {
            String userId = jwtParser.parse(authorization.substring(7).trim()).getSubject();
            if (userId == null || userId.isBlank()) {
                return Response.status(Response.Status.UNAUTHORIZED).build();
            }
            return Response.ok(manager.findCompaniesByUserId(userId)).build();
        } catch (ParseException e) {
            return Response.status(Response.Status.UNAUTHORIZED).build();
        }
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
