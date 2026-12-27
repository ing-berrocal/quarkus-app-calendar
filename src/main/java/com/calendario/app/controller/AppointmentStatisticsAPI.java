package com.calendario.app.controller;

import java.util.List;

import com.calendario.app.model.AppointmentStatistics;
import com.calendario.app.model.AppointmentDailyStatistics;
import com.calendario.app.service.AppointmentStatisticsManager;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.core.MediaType;

@Path("/statics/appoinment")
@Produces(MediaType.APPLICATION_JSON)
public class AppointmentStatisticsAPI {

    @Inject
    AppointmentStatisticsManager statisticsManager;

    @GET
    @Operation(summary = "Get monthly appointment statistics")
    @APIResponse(responseCode = "200", description = "Monthly confirmed and pending appointment counts")
    @APIResponse(responseCode = "400", description = "Invalid or incomplete date filters")
    public List<AppointmentStatistics> getStatistics(
            @Parameter(description = "Month 1-12 in the current server year; exclusive with the date range")
            @QueryParam("month") String month,
            @Parameter(description = "Inclusive range start, YYYY-MM-DD")
            @QueryParam("startDate") String startDate,
            @Parameter(description = "Inclusive range end, YYYY-MM-DD")
            @QueryParam("endDate") String endDate) {
        return statisticsManager.getStatistics(month, startDate, endDate);
    }

    @GET
    @Path("/{tenant}")
    @Operation(summary = "Get monthly appointment statistics for a tenant")
    @APIResponse(responseCode = "200", description = "Monthly confirmed and pending appointment counts")
    @APIResponse(responseCode = "400", description = "Invalid or incomplete date filters")
    public List<AppointmentStatistics> getStatisticsForTenant(
            @PathParam("tenant") @Size(max = 10) String tenant,
            @Parameter(description = "Month 1-12 in the current server year; exclusive with the date range")
            @QueryParam("month") String month,
            @Parameter(description = "Inclusive range start, YYYY-MM-DD")
            @QueryParam("startDate") String startDate,
            @Parameter(description = "Inclusive range end, YYYY-MM-DD")
            @QueryParam("endDate") String endDate) {
        return statisticsManager.getStatistics(month, startDate, endDate, tenant);
    }

    @GET
    @Path("/daily")
    @Operation(summary = "Get daily appointment counts for a month")
    @APIResponse(responseCode = "200", description = "Active appointment count for every day of the month")
    @APIResponse(responseCode = "400", description = "Invalid or missing month or invalid year")
    public List<AppointmentDailyStatistics> getDailyStatistics(
            @Parameter(description = "Month 1-12", required = true) @QueryParam("month") String month,
            @Parameter(description = "Year 1-9999; defaults to the current server year")
            @QueryParam("year") String year) {
        return statisticsManager.getDailyStatistics(month, year);
    }

    @GET
    @Path("/{tenant}/daily")
    @Operation(summary = "Get daily appointment counts for a tenant")
    @APIResponse(responseCode = "200", description = "Active appointment count for every day of the month")
    @APIResponse(responseCode = "400", description = "Invalid or missing month or invalid year")
    public List<AppointmentDailyStatistics> getDailyStatisticsForTenant(
            @PathParam("tenant") @Size(max = 10) String tenant,
            @Parameter(description = "Month 1-12", required = true) @QueryParam("month") String month,
            @Parameter(description = "Year 1-9999; defaults to the current server year")
            @QueryParam("year") String year) {
        return statisticsManager.getDailyStatistics(month, year, tenant);
    }
}
