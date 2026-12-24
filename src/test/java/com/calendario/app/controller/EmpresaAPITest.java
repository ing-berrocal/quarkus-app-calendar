package com.calendario.app.controller;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.calendario.app.model.Empresa;
import com.calendario.app.service.EmpresaManager;

import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

@QuarkusTest
class EmpresaAPITest {
    private static final String REQUEST = """
            {"tenant":"acme","nit":"123","razonSocial":"Acme","correoElectronico":"info@example.com"}
            """;
    private static final Empresa EMPRESA = new Empresa(
            1L, "acme", "123", "Acme", "info@example.com", LocalDateTime.of(2026, 1, 1, 10, 0));

    @InjectMock
    EmpresaManager manager;

    @Test
    void createsAndListsCompanies() {
        when(manager.create(any())).thenReturn(EMPRESA);
        when(manager.findAll()).thenReturn(List.of(EMPRESA));

        given().basePath("/api").contentType("application/json").body(REQUEST)
                .when().post("/empresa")
                .then().statusCode(201).header("Location", endsWith("/api/empresa/1"))
                .body("tenant", equalTo("acme")).body("id", equalTo(1));
        verify(manager).create(new Empresa(null, "acme", "123", "Acme", "info@example.com", null));

        given().basePath("/api").when().get("/empresa")
                .then().statusCode(200).body("$", hasSize(1)).body("[0].tenant", equalTo("acme"));
    }

    @Test
    void getsAndUpdatesCompaniesAndReturnsNotFound() {
        when(manager.findById(1L)).thenReturn(Optional.of(EMPRESA));
        when(manager.findById(9L)).thenReturn(Optional.empty());
        when(manager.update(eq(1L), any())).thenReturn(Optional.of(EMPRESA));
        when(manager.update(eq(9L), any())).thenReturn(Optional.empty());

        given().basePath("/api").when().get("/empresa/1")
                .then().statusCode(200).body("razonSocial", equalTo("Acme"));
        given().basePath("/api").when().get("/empresa/9").then().statusCode(404);
        given().basePath("/api").contentType("application/json").body(REQUEST)
                .when().put("/empresa/1").then().statusCode(200).body("tenant", equalTo("acme"));
        given().basePath("/api").contentType("application/json").body(REQUEST)
                .when().put("/empresa/9").then().statusCode(404);
    }

    @Test
    void rejectsInvalidRequests() {
        given().basePath("/api").contentType("application/json")
                .body("{\"tenant\":\"12345678901\",\"nit\":\"\",\"razonSocial\":\"Acme\","
                        + "\"correoElectronico\":\"not-an-email\"}")
                .when().post("/empresa").then().statusCode(400);
        given().basePath("/api").contentType("application/json").body("{}")
                .when().put("/empresa/1").then().statusCode(400);
    }
}
