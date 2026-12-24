package com.calendario.app.controller;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import com.calendario.app.model.TenantUser;
import com.calendario.app.service.TenantUserManager;

import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

@QuarkusTest
class TenantUserAPITest {
    private static final String REQUEST =
            "{\"tenant\":\"acme\",\"userId\":\"auth0|123\",\"email\":\"user@example.com\"}";
    private static final TenantUser MEMBERSHIP =
            new TenantUser("acme", "auth0|123", "user@example.com");

    @InjectMock
    TenantUserManager manager;

    @Test
    void createsListsGetsUpdatesAndDeletesMemberships() {
        when(manager.create(any())).thenReturn(MEMBERSHIP);
        when(manager.findAll()).thenReturn(List.of(MEMBERSHIP));
        when(manager.findByTenant("acme")).thenReturn(List.of(MEMBERSHIP));
        when(manager.findById("acme", "auth0|123")).thenReturn(Optional.of(MEMBERSHIP));
        when(manager.update("acme", "auth0|123", MEMBERSHIP)).thenReturn(Optional.of(MEMBERSHIP));
        when(manager.delete("acme", "auth0|123")).thenReturn(true);

        given().basePath("/api").contentType("application/json").body(REQUEST)
                .when().post("/tenant-users")
                .then().statusCode(201).body("tenant", equalTo("acme"));
        verify(manager).create(MEMBERSHIP);

        given().basePath("/api").when().get("/tenant-users")
                .then().statusCode(200).body("$", hasSize(1));
        given().basePath("/api").when().get("/tenant-users/acme")
                .then().statusCode(200).body("$", hasSize(1));
        given().basePath("/api").when().get("/tenant-users/acme/auth0|123")
                .then().statusCode(200).body("email", equalTo("user@example.com"));

        given().basePath("/api").contentType("application/json").body(REQUEST)
                .when().put("/tenant-users/acme/auth0|123")
                .then().statusCode(200).body("userId", equalTo("auth0|123"));
        given().basePath("/api").when().delete("/tenant-users/acme/auth0|123")
                .then().statusCode(204);
    }

    @Test
    void rejectsInvalidRequests() {
        given().basePath("/api").contentType("application/json")
                .body("{\"tenant\":\"12345678901\",\"userId\":\"\",\"email\":\"invalid\"}")
                .when().post("/tenant-users").then().statusCode(400);
    }
}
