package com.calendario.app.controller;

import com.calendario.app.exception.AppointmentException;
import com.calendario.app.model.Customer;
import com.calendario.app.model.request.CustomerRequest;
import com.calendario.app.model.request.SearchRequest;
import com.calendario.app.service.CustomerManager;

import io.quarkus.security.Authenticated;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.BadRequestException;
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

//@Authenticated
@Path("/customer")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class CustomerAPI {
    
    private final CustomerManager customerManager;

    public CustomerAPI(CustomerManager customerManager){
        this.customerManager = customerManager;
    }

    @GET
    public Response getCustomers(@QueryParam("tenant") @Size(max = 10) String tenant) {
        return Response.ok(tenant == null
                ? customerManager.getCustomers()
                : customerManager.getCustomers(tenant)).build();
    }

    @GET
    @Path("/{tenant}")
    public Response getCustomersForTenant(@PathParam("tenant") @Size(max = 10) String tenant) {
        return Response.ok(customerManager.getCustomers(tenant)).build();
    }

    @POST
    @Path("/by-document")
    public Response getCustomerByDocument(CustomerRequest customerRequest) {
        return getCustomerByDocument(customerRequest, customerRequest.getTenant());
    }

    private Response getCustomerByDocument(CustomerRequest customerRequest, String tenant) {
        return (tenant == null
                ? customerManager.getCustomerByDocumentNumber(customerRequest.getDocumentNumber())
                : customerManager.getCustomerByDocumentNumber(
                        customerRequest.getDocumentNumber(), tenant))
            .map(customer -> Response.ok(customer).build())
            .orElseGet(() -> Response.status(Response.Status.NOT_FOUND).build()
            );
    }

    @POST
    @Path("/{tenant}/by-document")
    public Response getCustomerByDocumentForTenant(
            @PathParam("tenant") @Size(max = 10) String tenant,
            @Valid CustomerRequest customerRequest) {
        return getCustomerByDocument(customerRequest, tenant);
    }

    @POST
    @Path("/search")
    public Response getSearched(@Valid SearchRequest customerRequest) {
        return getSearched(customerRequest, customerRequest.getTenant());
    }

    private Response getSearched(SearchRequest customerRequest, String tenant) {
        return Response.ok(tenant == null
                ? customerManager.searchCustomer(customerRequest.getText())
                : customerManager.searchCustomer(customerRequest.getText(), tenant)).build();
    }

    @POST
    @Path("/{tenant}/search")
    public Response getSearchedForTenant(
            @PathParam("tenant") @Size(max = 10) String tenant,
            @Valid SearchRequest customerRequest) {
        return Response.ok(customerManager.searchCustomer(customerRequest.getText(), tenant)).build();
    }

    @POST
    public Response addCustomer(@Valid CustomerRequest customerRequest) {
        return addCustomer(customerRequest, customerRequest.getTenant());
    }

    private Response addCustomer(CustomerRequest customerRequest, String tenant) {
        /*
        customerManager.getCustomerByDocumentNumber(customerRequest.getDocumentNumber())
            .ifPresent(customer -> {
                throw new AppointmentException("Customer already exists with document number: " + customerRequest.getDocumentNumber());
            });
            */
           
        Customer customer = new Customer();
        customer.setFullname(customerRequest.getFullName());
        customer.setDocumentNumber(customerRequest.getDocumentNumber());    
        customer.setTelephone(customerRequest.getTelephone());
        customer.setAddress(customerRequest.getAddress());
        customer.setEmail(customerRequest.getEmail());
        customer.setState(true);
        customer.setTenant(tenant);

        customerManager.addCustomer(customer);
        
        return Response.status(Response.Status.CREATED).entity(customer).build();
    }

    @POST
    @Path("/{tenant}")
    public Response addCustomerForTenant(
            @PathParam("tenant") @Size(max = 10) String tenant,
            @Valid CustomerRequest customerRequest) {
        return addCustomer(customerRequest, tenant);
    }

    @PUT
    public Response updateCustomer(@Valid CustomerRequest customerRequest) {
        return updateCustomer(customerRequest, customerRequest.getTenant());
    }

    private Response updateCustomer(CustomerRequest customerRequest, String tenant) {
        if (customerRequest.getId() == null) {
            throw new BadRequestException("Customer id is required");
        }

           
        Customer customer = new Customer();
        customer.setFullname(customerRequest.getFullName());
        customer.setDocumentNumber(customerRequest.getDocumentNumber());    
        customer.setTelephone(customerRequest.getTelephone());
        customer.setAddress(customerRequest.getAddress());
        customer.setTenant(tenant);
        //customer.setState(true);
        customerManager.updateTercero(customerRequest.getId(), customer);
        
        return Response.status(Response.Status.CREATED).entity(customer).build();
    }

    @PUT
    @Path("/{tenant}")
    public Response updateCustomerForTenant(
            @PathParam("tenant") @Size(max = 10) String tenant,
            @Valid CustomerRequest customerRequest) {
        return updateCustomer(customerRequest, tenant);
    }

    @GET
    @Path("/by-id/{id}")
    public Response getCustomerById(@PathParam("id") Long id,
            @QueryParam("tenant") @Size(max = 10) String tenant) {
        return (tenant == null ? customerManager.getCustomerById(id) : customerManager.getCustomerById(id, tenant))
            .map(customer -> Response.ok(customer).build())
            .orElseGet(() -> Response.status(Response.Status.NOT_FOUND).build());
    }

    @GET
    @Path("/{tenant}/by-id/{id}")
    public Response getCustomerByIdForTenant(
            @PathParam("tenant") @Size(max = 10) String tenant,
            @PathParam("id") Long id) {
        return customerManager.getCustomerById(id, tenant)
                .map(customer -> Response.ok(customer).build())
                .orElseGet(() -> Response.status(Response.Status.NOT_FOUND).build());
    }
}
