package com.calendario.app.controller;

import java.net.URI;
import java.util.List;

import com.calendario.app.model.Empresa;
import com.calendario.app.model.request.EmpresaRequest;
import com.calendario.app.service.EmpresaManager;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.core.Context;

@Path("/empresa")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class EmpresaAPI {
    private final EmpresaManager manager;

    public EmpresaAPI(EmpresaManager manager) {
        this.manager = manager;
    }

    @GET
    public List<Empresa> list() {
        return manager.findAll();
    }

    @GET
    @Path("/{id}")
    public Response get(@PathParam("id") Long id) {
        return manager.findById(id)
                .map(empresa -> Response.ok(empresa).build())
                .orElseGet(() -> Response.status(Response.Status.NOT_FOUND).build());
    }

    @POST
    public Response create(@NotNull @Valid EmpresaRequest request, @Context UriInfo uriInfo) {
        Empresa created = manager.create(toModel(request));
        URI location = uriInfo.getAbsolutePathBuilder().path(created.id().toString()).build();
        return Response.created(location).entity(created).build();
    }

    @PUT
    @Path("/{id}")
    public Response update(@PathParam("id") Long id, @NotNull @Valid EmpresaRequest request) {
        return manager.update(id, toModel(request))
                .map(empresa -> Response.ok(empresa).build())
                .orElseGet(() -> Response.status(Response.Status.NOT_FOUND).build());
    }

    private Empresa toModel(EmpresaRequest request) {
        return new Empresa(null, request.tenant(), request.nit(), request.razonSocial(),
                request.correoElectronico(), null);
    }
}
