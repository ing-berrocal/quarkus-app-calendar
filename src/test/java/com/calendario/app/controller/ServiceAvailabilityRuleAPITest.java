package com.calendario.app.controller;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

import com.calendario.app.model.AvailabilityRuleRecurrence;
import com.calendario.app.model.ServiceAvailabilityRule;
import com.calendario.app.service.ServiceAvailabilityRuleManager;

import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.ws.rs.NotFoundException;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;

@QuarkusTest
class ServiceAvailabilityRuleAPITest {

    @InjectMock
    ServiceAvailabilityRuleManager ruleManager;

    @Test
    void getRules_returnsRulesForService() {
        Mockito.when(ruleManager.findByServiceId(4L)).thenReturn(List.of(
                new ServiceAvailabilityRule(
                        7L,
                        4L,
                        AvailabilityRuleRecurrence.WEEKLY,
                        null,
                        DayOfWeek.MONDAY,
                        LocalTime.of(13, 0),
                        LocalTime.of(14, 0))));

        given().basePath("/api")
                .when().get("/service/4/availability-rules")
                .then()
                .statusCode(200)
                .body("$", hasSize(1))
                .body("[0].recurrenceType", equalTo("WEEKLY"))
                .body("[0].dayOfWeek", equalTo("MONDAY"));
    }

    @Test
    void createRule_rejectsIncompleteTimeRange() {
        given().basePath("/api")
                .contentType(ContentType.JSON)
                .body("""
                        {
                          "recurrenceType": "DATE",
                          "date": "2026-12-25",
                          "startTime": "13:00"
                        }
                        """)
                .when().post("/service/4/availability-rules")
                .then()
                .statusCode(400);

        Mockito.verify(ruleManager, Mockito.never())
                .create(eq(4L), any());
    }

    @Test
    void createRule_returnsCreatedRule() {
        Mockito.when(ruleManager.create(eq(4L), any()))
                .thenReturn(new ServiceAvailabilityRule(
                        7L,
                        4L,
                        AvailabilityRuleRecurrence.DATE,
                        java.time.LocalDate.of(2026, 12, 25),
                        null,
                        null,
                        null));

        given().basePath("/api")
                .contentType(ContentType.JSON)
                .body("""
                        {
                          "recurrenceType": "DATE",
                          "date": "2026-12-25"
                        }
                        """)
                .when().post("/service/4/availability-rules")
                .then()
                .statusCode(201)
                .body("id", equalTo(7))
                .body("recurrenceType", equalTo("DATE"));
    }

    @Test
    void updateRule_returnsUpdatedRule() {
        Mockito.when(ruleManager.update(eq(4L), eq(7L), any()))
                .thenReturn(new ServiceAvailabilityRule(
                        7L,
                        4L,
                        AvailabilityRuleRecurrence.WEEKLY,
                        null,
                        DayOfWeek.FRIDAY,
                        LocalTime.of(9, 0),
                        LocalTime.of(10, 0)));

        given().basePath("/api")
                .contentType(ContentType.JSON)
                .body("""
                        {
                          "recurrenceType": "WEEKLY",
                          "dayOfWeek": "FRIDAY",
                          "startTime": "09:00",
                          "endTime": "10:00"
                        }
                        """)
                .when().put("/service/4/availability-rules/7")
                .then()
                .statusCode(200)
                .body("id", equalTo(7))
                .body("dayOfWeek", equalTo("FRIDAY"));
    }

    @Test
    void deleteRule_returnsNotFoundForUnknownRule() {
        Mockito.doThrow(new NotFoundException())
                .when(ruleManager).delete(4L, 99L);

        given().basePath("/api")
                .when().delete("/service/4/availability-rules/99")
                .then()
                .statusCode(404);
    }
}
