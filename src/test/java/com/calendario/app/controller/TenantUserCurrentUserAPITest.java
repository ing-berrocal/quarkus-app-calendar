package com.calendario.app.controller;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import org.eclipse.microprofile.config.ConfigProvider;
import org.junit.jupiter.api.Test;

import com.calendario.app.model.CompanyTenant;
import com.calendario.app.service.TenantUserManager;

import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import io.smallrye.jwt.build.Jwt;

@QuarkusTest
@TestProfile(TenantUserCurrentUserAPITest.JwtProfile.class)
class TenantUserCurrentUserAPITest {
    private static final String ISSUER = "https://issuer.example";
    private static final String AUDIENCE = "calendar";
    private static final String PATH = "/api/tenant-users/users/me/tenants";

    @InjectMock
    TenantUserManager manager;

    public static class JwtProfile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            KeyPair keys = generateKeyPair();
            return Map.of(
                    "mp.jwt.verify.publickey", Base64.getEncoder().encodeToString(keys.getPublic().getEncoded()),
                    "test.jwt.privatekey", Base64.getEncoder().encodeToString(keys.getPrivate().getEncoded()),
                    "mp.jwt.verify.issuer", ISSUER,
                    "mp.jwt.verify.audiences", AUDIENCE);
        }
    }

    @Test
    void returnsCompaniesForVerifiedSubject() {
        when(manager.findCompaniesByUserId("auth0|123")).thenReturn(List.of(
                new CompanyTenant("acme", "Acme Ltd"),
                new CompanyTenant("other", "Other Ltd")));
        String token = Jwt.issuer(ISSUER).audience(AUDIENCE).subject("auth0|123").sign(privateKey());

        given().auth().oauth2(token).when().get(PATH).then()
                .statusCode(200).body("$", hasSize(2))
                .body("[0].tenant", equalTo("acme"))
                .body("[0].razonSocial", equalTo("Acme Ltd"))
                .body("[0].size()", equalTo(2))
                .body("[1].tenant", equalTo("other"))
                .body("[1].razonSocial", equalTo("Other Ltd"));
        verify(manager).findCompaniesByUserId("auth0|123");
    }

    @Test
    void returnsEmptyListWhenUserHasNoMemberships() {
        when(manager.findCompaniesByUserId("unknown")).thenReturn(List.of());
        String token = Jwt.issuer(ISSUER).audience(AUDIENCE).subject("unknown").sign(privateKey());

        given().auth().oauth2(token).when().get(PATH).then().statusCode(200).body("$", hasSize(0));
    }

    @Test
    void rejectsMissingInvalidAndUntrustedTokens() {
        given().when().get(PATH).then().statusCode(401);
        given().header("Authorization", "Bearer ").when().get(PATH).then().statusCode(401);
        given().header("Authorization", "Bearer invalid").when().get(PATH).then().statusCode(401);
        given().auth().oauth2(Jwt.issuer(ISSUER).audience(AUDIENCE).subject("auth0|123")
                .sign(generateKeyPair().getPrivate())).when().get(PATH).then().statusCode(401);
        given().auth().oauth2(Jwt.issuer("https://wrong.example").audience(AUDIENCE).subject("auth0|123")
                .sign(privateKey())).when().get(PATH).then().statusCode(401);
        given().auth().oauth2(Jwt.issuer(ISSUER).audience("wrong").subject("auth0|123")
                .sign(privateKey())).when().get(PATH).then().statusCode(401);
        given().auth().oauth2(Jwt.issuer(ISSUER).audience(AUDIENCE).sign(privateKey()))
                .when().get(PATH).then().statusCode(401);
        verifyNoInteractions(manager);
    }

    private static PrivateKey privateKey() {
        String encoded = ConfigProvider.getConfig().getValue("test.jwt.privatekey", String.class);
        try {
            return KeyFactory.getInstance("RSA").generatePrivate(
                    new PKCS8EncodedKeySpec(Base64.getDecoder().decode(encoded)));
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException(e);
        }
    }

    private static KeyPair generateKeyPair() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
