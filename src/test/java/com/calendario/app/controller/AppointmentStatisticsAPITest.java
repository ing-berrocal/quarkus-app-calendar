package com.calendario.app.controller;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItems;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import com.calendario.persistence.appointment.AppointmentMonthlyCount;
import com.calendario.persistence.appointment.AppointmentDailyCount;
import com.calendario.persistence.appointment.AppointmentRepository;

import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

@QuarkusTest
class AppointmentStatisticsAPITest {

    @InjectMock
    AppointmentRepository repository;

    @Test
    void returnsMonthlyStatisticsForInclusiveRange() {
        LocalDate start = LocalDate.of(2025, 12, 31);
        LocalDate end = LocalDate.of(2026, 1, 1);
        when(repository.getMonthlyCounts(start, end)).thenReturn(List.of(
                new AppointmentMonthlyCount(2025, 12, "CONFIRMED", 1),
                new AppointmentMonthlyCount(2026, 1, "CREATED", 2)));
        given().queryParam("startDate", start.toString()).queryParam("endDate", end.toString())
                .when().get("/api/statics/appoinment")
                .then().statusCode(200)
                .body("size()", equalTo(2))
                .body("[0].year", equalTo(2025))
                .body("[0].month", equalTo(12))
                .body("[0].confirmed", equalTo(1))
                .body("[0].pending", equalTo(0))
                .body("[1].year", equalTo(2026))
                .body("[1].month", equalTo(1))
                .body("[1].confirmed", equalTo(0))
                .body("[1].pending", equalTo(2));
    }

    @Test
    void monthlyStatisticsAreFilteredByTenantPath() {
        LocalDate start = LocalDate.of(2026, 1, 1);
        LocalDate end = LocalDate.of(2026, 1, 31);
        when(repository.getMonthlyCounts(start, end, "tenant-a")).thenReturn(List.of(
                new AppointmentMonthlyCount(2026, 1, "CONFIRMED", 2)));

        given().queryParam("startDate", start.toString()).queryParam("endDate", end.toString())
                .when().get("/api/statics/appoinment/tenant-a")
                .then().statusCode(200)
                .body("[0].confirmed", equalTo(2))
                .body("[0].pending", equalTo(0));
    }

    @Test
    void rejectsInvalidFiltersWithBadRequest() {
        given().when().get("/api/statics/appoinment").then().statusCode(400);
        given().queryParam("month", 13).when().get("/api/statics/appoinment").then().statusCode(400);
        given().queryParam("startDate", "invalid").queryParam("endDate", "2026-01-01")
                .when().get("/api/statics/appoinment").then().statusCode(400);
        given().queryParam("month", 1).queryParam("startDate", "2026-01-01")
                .queryParam("endDate", "2026-01-31")
                .when().get("/api/statics/appoinment").then().statusCode(400);
    }

    @Test
    void acceptsMonthInCurrentYear() {
        YearMonth month = YearMonth.of(LocalDate.now().getYear(), 1);
        when(repository.getMonthlyCounts(month.atDay(1), month.atEndOfMonth())).thenReturn(List.of());
        given().queryParam("month", 1).when().get("/api/statics/appoinment")
                .then().statusCode(200)
                .body("size()", equalTo(1))
                .body("[0].year", equalTo(month.getYear()))
                .body("[0].month", equalTo(1))
                .body("[0].confirmed", equalTo(0))
                .body("[0].pending", equalTo(0));
    }

    @Test
    void documentsTheEndpointAndItsParameters() {
        given().accept("application/json").when().get("/q/openapi?format=json")
                .then().statusCode(200)
                .body("paths.'/api/statics/appoinment'.get.parameters.name",
                        hasItems("month", "startDate", "endDate"))
                .body("paths.'/api/statics/appoinment'.get.responses.'200'.content.'application/json'.schema.type",
                        equalTo("array"));
    }

    @Test
    void returnsDailyCountsForTheSelectedMonth() {
        LocalDate start = LocalDate.of(2024, 2, 1);
        LocalDate end = LocalDate.of(2024, 2, 29);
        when(repository.getDailyCounts(start, end)).thenReturn(List.of(new AppointmentDailyCount(end, 2)));
        given().queryParam("month", 2).queryParam("year", 2024)
                .when().get("/api/statics/appoinment/daily")
                .then().statusCode(200)
                .body("size()", equalTo(29))
                .body("[0].day", equalTo(1))
                .body("[0].count", equalTo(0))
                .body("[28].day", equalTo(29))
                .body("[28].count", equalTo(2));
    }

    @Test
    void dailyStatisticsAreFilteredByTenantPath() {
        LocalDate start = LocalDate.of(2024, 2, 1);
        LocalDate end = LocalDate.of(2024, 2, 29);
        when(repository.getDailyCounts(start, end, "tenant-a"))
                .thenReturn(List.of(new AppointmentDailyCount(end, 2)));

        given().queryParam("month", 2).queryParam("year", 2024)
                .when().get("/api/statics/appoinment/tenant-a/daily")
                .then().statusCode(200)
                .body("size()", equalTo(29))
                .body("[28].count", equalTo(2));
    }

    @Test
    void dailyEndpointRejectsInvalidFiltersAndIsDocumented() {
        given().when().get("/api/statics/appoinment/daily").then().statusCode(400);
        given().queryParam("month", 13).when().get("/api/statics/appoinment/daily").then().statusCode(400);
        given().queryParam("month", 2).queryParam("year", "bad")
                .when().get("/api/statics/appoinment/daily").then().statusCode(400);
        given().accept("application/json").when().get("/q/openapi?format=json")
                .then().statusCode(200)
                .body("paths.'/api/statics/appoinment/daily'.get.parameters.name", hasItems("month", "year"))
                .body("paths.'/api/statics/appoinment/daily'.get.responses.'200'.content.'application/json'.schema.type",
                        equalTo("array"));
    }
}
