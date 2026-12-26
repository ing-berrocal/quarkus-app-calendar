/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/UnitTests/JUnit5TestClass.java to edit this template
 */
package com.calendario.app.controller;

import com.calendario.app.model.Service;
import com.calendario.app.model.ServiceInstanceState;
import com.calendario.app.model.request.ServiceRequest;
import com.calendario.app.service.ServiceManager;
import com.calendario.domain.model.ServiceInstance;

import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;
import java.util.Optional;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
class ServiceAPITest {

    @InjectMock
    //@Mock
    ServiceManager serviceManager;

    RequestSpecification rq = given().basePath("/api");

    @org.junit.jupiter.api.BeforeAll
    static void beforeAll() {
        // Runs once before all tests. Add global setup here if needed.
        /*
        ServiceManager mock = Mockito.mock(ServiceManager.class);
        Mockito.when(mock.greet("Stuart")).thenReturn("A mock for Stuart");
        QuarkusMock.installMockForType(mock, ServiceManager.class);  
        */
    }

    @Test
    void testGetAllServices() {

        var service = new Service(1L, "Test", "Desc", 30, 1);
        Mockito.when(serviceManager.findAll("acme")).thenReturn(List.of(service));

        given().basePath("/api")
        .when().get("/service/acme")
        .then()
            .statusCode(200)
            .body("$", hasSize(1))
            .body("[0].title", equalTo("Test"));
    }

    @Test
    void testGetServicesByInstance() {

        Long serviceId = 1L;
        var instance = new ServiceInstance(serviceId, "Employee1", ServiceInstanceState.ACTIVE, 7L);
        Mockito.when(serviceManager.findByServiceId("acme", serviceId)).thenReturn(List.of(instance));

        given().basePath("/api")
        .queryParam("service-id", serviceId)
        .when().get("/service/acme/instance")
        .then()
            .statusCode(200)
            .body("$", hasSize(1))
            .body("[0].employeeName", equalTo("Employee1"))
            .body("[0].employee_id", equalTo(7))
            ;
    }

    @Test
    void testGetServicesById_found() {
        
        var service = new Service(1L, "Test", "Desc", 30, 1);
        Mockito.when(serviceManager.findById("acme", 1L)).thenReturn(service);

        given().basePath("/api")
        .when().pathParam("id", 1)
        .get("/service/acme/by/{id}")
        .then()
            .statusCode(200)
            .body("serviceId", equalTo(1))
            .body("title", equalTo("Test"));
    }

    @Test
    void testGetServicesById_notFound() {
        Mockito.when(serviceManager.findById(Mockito.eq("acme"), Mockito.anyLong())).thenThrow(new jakarta.ws.rs.NotFoundException());

        given().basePath("/api")
        .when().get("/service/acme/by/99")
        .then()
            .statusCode(404); // O ajusta según el comportamiento real
    }

    @Test
    void testAddService_success() {

        ServiceRequest req = new ServiceRequest();
        req.setTitle("New Service");
        req.setDescription("Desc");
        req.setDurationInMinute(30);
        req.setServiceConcurrency(1);

        Mockito.when(
            serviceManager.persist(
                Mockito.eq("acme"), Mockito.any(Service.class)
                )
            )
        .thenReturn(new Service(2L, "New Service", "Desc", 30, 1));

        given().basePath("/api")
        .contentType(ContentType.JSON)
        .body(req)
        .when().post("/service/acme")
        .then()
            .statusCode(201)
            .header("Location", endsWith("/api/service/acme/by/2"));
    }

    @Test
    void testAddService_invalidRequest() {

        ServiceRequest req = new ServiceRequest(); // Faltan campos requeridos

        given().basePath("/api")
        .contentType(ContentType.JSON)
        .body(req)
        .when().post("/service/acme")
        .then()
            .statusCode(400);
    }

    @Test
    void testEditServices_notImplemented() {

        ServiceRequest req = new ServiceRequest();
        req.setTitle("Edit");
        req.setDescription("EditDesc");
        req.setDurationInMinute(20);
        req.setServiceConcurrency(2);

        given().basePath("/api")
        .contentType(ContentType.JSON)
        .body(req)
        .when()
        .pathParam("id", 1)
        .put("/service/acme/edit/{id}")
        .then()
            .statusCode(200); // O ajusta según el comportamiento real
    }

    @Test
    void testEditStatus_success() {
        given().basePath("/api")
        .contentType(ContentType.JSON)
        .body("{\"state\": false}")
        .when().put("/service/acme/status/1")
        .then()
            .statusCode(200);
    }

    @Test
    void testEditServiceInstance_success() {
        Mockito.when(serviceManager.editServiceInstance("acme", 1L, 7L, ServiceInstanceState.INACTIVE))
                .thenReturn(Optional.of(new ServiceInstance(
                        1L, "John Doe", ServiceInstanceState.INACTIVE, 7L)));

        given().basePath("/api")
        .contentType(ContentType.JSON)
        .body("{\"employeeId\":7,\"state\":\"INACTIVE\"}")
        .when()
        .put("/service/acme/instance/1")
        .then()
            .statusCode(200)
            .body("serviceInstanceId", equalTo(1))
            .body("employeeName", equalTo("John Doe"))
            .body("employee_id", equalTo(7))
            .body("status", equalTo("INACTIVE"));
    }

    @Test
    void testEditServiceInstance_notFound() {
        Mockito.when(serviceManager.editServiceInstance("acme", 99L, 7L, ServiceInstanceState.ACTIVE))
                .thenReturn(Optional.empty());

        given().basePath("/api")
        .contentType(ContentType.JSON)
        .body("{\"employeeId\":7,\"state\":\"ACTIVE\"}")
        .when()
        .put("/service/acme/instance/99")
        .then()
            .statusCode(404);
    }

    @Test
    void testEditServiceInstance_invalidRequest() {
        given().basePath("/api")
        .contentType(ContentType.JSON)
        .body("{\"employeeId\":7}")
        .when()
        .put("/service/acme/instance/1")
        .then()
            .statusCode(400);
    }

    @Test
    void testEditServiceInstance_allowState() {
        Mockito.when(serviceManager.editServiceInstance("acme", 1L, 7L, ServiceInstanceState.ALLOW))
                .thenReturn(Optional.of(new ServiceInstance(
                        1L, "John Doe", ServiceInstanceState.ALLOW, 7L)));

        given().basePath("/api")
        .contentType(ContentType.JSON)
        .body("{\"employeeId\":7,\"state\":\"ALLOW\"}")
        .when()
        .put("/service/acme/instance/1")
        .then()
            .statusCode(200)
            .body("status", equalTo("ALLOW"));
    }

    @Test
    void testEditServiceInstance_invalidState() {
        given().basePath("/api")
        .contentType(ContentType.JSON)
        .body("{\"employeeId\":7,\"state\":\"UNKNOWN\"}")
        .when()
        .put("/service/acme/instance/1")
        .then()
            .statusCode(400);
    }

    @Test
    void testAddServiceInstance_success() {
        Mockito.when(serviceManager.addServiceInstance("acme", 1L, 7L, ServiceInstanceState.ACTIVE))
                .thenReturn(Optional.of(new ServiceInstance(
                        10L, "John Doe", ServiceInstanceState.ACTIVE, 7L)));

        given().basePath("/api")
        .contentType(ContentType.JSON)
        .body("{\"serviceId\":1,\"employeeId\":7,\"state\":\"ACTIVE\"}")
        .when()
        .post("/service/acme/instance")
        .then()
            .statusCode(201)
            .body("serviceInstanceId", equalTo(10))
            .body("employee_id", equalTo(7))
            .body("status", equalTo("ACTIVE"));
    }

    @Test
    void testAddServiceInstance_notFound() {
        Mockito.when(serviceManager.addServiceInstance("acme", 99L, 7L, ServiceInstanceState.ACTIVE))
                .thenReturn(Optional.empty());

        given().basePath("/api")
        .contentType(ContentType.JSON)
        .body("{\"serviceId\":99,\"employeeId\":7,\"state\":\"ACTIVE\"}")
        .when()
        .post("/service/acme/instance")
        .then()
            .statusCode(404);
    }

    @Test
    void testDeleteServiceInstance_success() {
        Mockito.when(serviceManager.deleteServiceInstance("acme", 10L)).thenReturn(true);

        given().basePath("/api")
        .when()
        .delete("/service/acme/instance/10")
        .then()
            .statusCode(204);
    }

    @Test
    void testDeleteServiceInstance_notFound() {
        Mockito.when(serviceManager.deleteServiceInstance("acme", 99L)).thenReturn(false);

        given().basePath("/api")
        .when()
        .delete("/service/acme/instance/99")
        .then()
            .statusCode(404);
    }

    @Test
    void serviceRoutesRequireTenant() {
        given().basePath("/api").when().get("/service").then().statusCode(404);
    }
}
