package com.calendario.app.controller;

import java.util.List;

import com.calendario.app.model.AppointmentStatistics;
import com.calendario.app.service.AppointmentStatisticsManager;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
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
}
