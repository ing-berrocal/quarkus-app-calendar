/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/UnitTests/JUnit5TestClass.java to edit this template
 */
package com.calendario.app.controller;

import com.calendario.app.model.Appointment;
import com.calendario.app.model.AppointmentStatus;
import com.calendario.app.model.AppointmentView;
import com.calendario.app.model.request.AppointmentRequest;
import com.calendario.app.service.AppointmentManager;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import static io.restassured.RestAssured.given;
import io.vertx.core.json.JsonObject;
import jakarta.ws.rs.core.Response;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.hamcrest.Matchers.equalTo;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 *
 * @author ITPB-RH
 */
@QuarkusTest
public class AppointmentAPITest {

    @InjectMock
    AppointmentManager appointmentManager;

    @Test
    public void openApiDocumentsAppointmentStatusValues() throws Exception {
        String document = given().accept("application/json")
                .when().get("/q/openapi?format=json")
                .then().statusCode(200).extract().asString();
        JsonNode root = new ObjectMapper().readTree(document);
        JsonNode schemas = root.path("components").path("schemas");
        JsonNode requestStatuses = schemas.path("AppointmentStatusRequest").path("properties").path("status").path("enum");
        JsonNode responseStatuses = schemas.path("AppointmentStatus").path("enum");
        Set<String> requestValues = StreamSupport.stream(requestStatuses.spliterator(), false)
                .map(JsonNode::asText).collect(Collectors.toSet());
        Set<String> responseValues = StreamSupport.stream(responseStatuses.spliterator(), false)
                .map(JsonNode::asText).collect(Collectors.toSet());
        assertEquals(AppointmentStatus.values().length * 2, requestValues.size());
        assertEquals(AppointmentStatus.values().length, responseValues.size());
        for (AppointmentStatus status : AppointmentStatus.values()) {
            assertTrue(requestValues.contains(status.name()));
            assertTrue(requestValues.contains(status.getDescripcion()));
            assertTrue(responseValues.contains(status.getDescripcion()));
        }
        assertEquals("#/components/schemas/Appointment",
                root.path("paths").path("/api/appointment/edit-status").path("put").path("responses")
                        .path("200").path("content").path("application/json").path("schema").path("$ref").asText());
        assertEquals("#/components/schemas/AppointmentStatus",
                schemas.path("Appointment").path("properties").path("status").path("$ref").asText());
        assertEquals("#/components/schemas/AppointmentStatus",
                schemas.path("AppointmentView").path("properties").path("status").path("$ref").asText());
    }

    @Test
    public void addAppointmentReturnsCreatedStatus() {
        when(appointmentManager.createAppointment(any(Appointment.class))).thenReturn(
                new Appointment(1L, null, LocalTime.of(10, 0), LocalTime.of(10, 30),
                        1L, 3L, null, AppointmentStatus.CREATED));
        given().basePath("/api/appointment").contentType("application/json")
                .body("{\"requestDate\":\"" + LocalDate.now().plusDays(1)
                        + "\",\"requestTime\":\"10:00\",\"serviceId\":1,\"employeeId\":3}")
                .when().post("/add")
                .then().statusCode(201).body("status", equalTo("Creada"))
                .body("serviceId", equalTo(1)).body("employeeId", equalTo(3));
        org.mockito.Mockito.verify(appointmentManager).createAppointment(
                org.mockito.ArgumentMatchers.argThat(a -> Long.valueOf(1).equals(a.serviceId())
                        && Long.valueOf(3).equals(a.employeeId())));
    }

    @Test
    public void addAppointmentPassesTenant() {
        when(appointmentManager.createAppointment(any(Appointment.class))).thenAnswer(i -> i.getArgument(0));
        given().basePath("/api/appointment").contentType("application/json")
                .body("{\"requestDate\":\"" + LocalDate.now().plusDays(1)
                        + "\",\"requestTime\":\"10:00\",\"requestTimeEnd\":\"10:30\","
                        + "\"tenant\":\"tenant-a\"}")
                .when().post("/add")
                .then().statusCode(201).body("tenant", equalTo("tenant-a"));
        org.mockito.Mockito.verify(appointmentManager).createAppointment(
                org.mockito.ArgumentMatchers.argThat(a -> "tenant-a".equals(a.tenant())));
    }

    @Test
    public void tenantPathTakesPrecedenceWhenCreatingAppointment() {
        when(appointmentManager.createAppointment(any(Appointment.class))).thenAnswer(i -> i.getArgument(0));
        given().basePath("/api/appointment/tenant-a").contentType("application/json")
                .body("{\"requestDate\":\"" + LocalDate.now().plusDays(1)
                        + "\",\"requestTime\":\"10:00\",\"tenant\":\"tenant-b\"}")
                .when().post("/add")
                .then().statusCode(201).body("tenant", equalTo("tenant-a"));
        org.mockito.Mockito.verify(appointmentManager).createAppointment(
                org.mockito.ArgumentMatchers.argThat(a -> "tenant-a".equals(a.tenant())));
    }

    @Test
    public void getAppointmentsFiltersByTenant() {
        LocalDate date = LocalDate.now().plusDays(1);
        when(appointmentManager.getAppointment(date, java.util.Optional.empty(), "tenant-a")).thenReturn(List.of());
        given().basePath("/api/appointment")
                .queryParam("queryDate", date.toString())
                .queryParam("tenant", "tenant-a")
                .when().get()
                .then().statusCode(200);
        org.mockito.Mockito.verify(appointmentManager).getAppointment(date, java.util.Optional.empty(), "tenant-a");
    }

    @Test
    public void getAppointmentsAcceptsTenantInPath() {
        LocalDate date = LocalDate.now().plusDays(1);
        when(appointmentManager.getAppointment(date, java.util.Optional.empty(), "tenant-a")).thenReturn(List.of());
        given().basePath("/api/appointment/tenant-a")
                .queryParam("queryDate", date.toString())
                .when().get()
                .then().statusCode(200);
        org.mockito.Mockito.verify(appointmentManager).getAppointment(date, java.util.Optional.empty(), "tenant-a");
    }

    @Test
    public void addAppointmentRejectsPastDate() {
        given().basePath("/api/appointment").contentType("application/json")
                .body("{\"requestDate\":\"" + LocalDate.now().minusDays(1)
                        + "\",\"requestTime\":\"10:00\",\"serviceId\":1}")
                .when().post("/add")
                .then().statusCode(400);
    }

    @Test
    public void editAppointmentPassesServiceAndEmployee() {
        when(appointmentManager.updateAppointment(any(Appointment.class))).thenAnswer(i -> i.getArgument(0));
        given().basePath("/api/appointment").contentType("application/json")
                .body("{\"requestDate\":\"" + LocalDate.now().plusDays(1)
                        + "\",\"requestTime\":\"10:00\",\"requestTimeEnd\":\"11:00\","
                        + "\"serviceId\":1,\"employeeId\":3}")
                .when().put("/edit/12")
                .then().statusCode(200).body("serviceId", equalTo(1)).body("employeeId", equalTo(3))
                .body("endTime", equalTo("11:00:00"));
    }

    @Test
    public void addAppointmentAcceptsNullableIds() {
        when(appointmentManager.createAppointment(any(Appointment.class))).thenAnswer(i -> i.getArgument(0));
        given().basePath("/api/appointment").contentType("application/json")
                .body("{\"requestDate\":\"" + LocalDate.now().plusDays(1)
                        + "\",\"requestTime\":\"10:00\",\"requestTimeEnd\":\"10:30\"}")
                .when().post("/add")
                .then().statusCode(201);
        org.mockito.Mockito.verify(appointmentManager).createAppointment(
                org.mockito.ArgumentMatchers.argThat(a -> a.serviceId() == null && a.employeeId() == null));
    }

    @Test
    public void editStatusReturnsUpdatedStatus() {
        when(appointmentManager.updateAppoimentStatus(any(Appointment.class), eq("CONFIRMED"), eq("Confirmed")))
                .thenReturn(new Appointment(1L, null, LocalTime.of(10, 0), LocalTime.of(10, 30),
                        1L, null, null, AppointmentStatus.CONFIRMED));
        given().basePath("/api/appointment").contentType("application/json")
                .body("{\"appointmentId\":1,\"status\":\"CONFIRMED\",\"note\":\"Confirmed\"}")
                .when().put("/edit-status")
                .then().statusCode(200).body("status", equalTo("Confirmada"));
    }

    @Test
    public void editStatusRequiresNote() {
        given().basePath("/api/appointment").contentType("application/json")
                .body("{\"appointmentId\":1,\"status\":\"CONFIRMED\",\"note\":\" \"}")
                .when().put("/edit-status")
                .then().statusCode(400);
    }
    
    public AppointmentAPITest() {
    }
    
    
    @BeforeAll
    public static void setUpClass() {
    }
    
    @AfterAll
    public static void tearDownClass() {
    }
    
    @BeforeEach
    public void setUp() {
    }
    
    @AfterEach
    public void tearDown() {
    }

    /**
     * Test of getCalendar method, of class AppointmentAPI.
     */
    //@Test
    public void testGetCalendar() {
        System.out.println("getCalendar");
        AppointmentAPI instance = new AppointmentAPI();
        List<Appointment> expResult = null;
        List<AppointmentView> result = instance.getCalendarAppointments(null);
        assertEquals(expResult, result);
        // TODO review the generated test code and remove the default call to fail.
        fail("The test case is a prototype.");
    }

    /**
     * Test of addAppointment method, of class AppointmentAPI.
     */
    //@Test
    public void testAddAppointment() {
        
        JsonObject json = new JsonObject("""
                                         {
                                             "requestDate":"2025-03-01",
                                             "requestTime":"14:00",
                                             "serviceInstanceId":1
                                         }
                                         """);
        given()
          .when()
                //.pathParams(map)
                //.queryParam(string, clctn)
                .body(json.toString())
                .post("/add")
          .then()
             .statusCode(400);
        
        
    }
    
}
