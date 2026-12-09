package io.apicurio.registry.noprofile.ccompat.rest.v7;

import io.apicurio.registry.AbstractResourceTestBase;
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.hasItem;

/**
 * The deletion switches default to off in tests, so permanent deletes through the
 * Confluent-compatible API must be refused with 405 and must not remove anything.
 */
@QuarkusTest
public class CCompatDeletionDisabledTest extends AbstractResourceTestBase {

    private static final String SCHEMA_V1 = "{\"schema\":\"{\\\"type\\\":\\\"record\\\",\\\"name\\\":\\\"R\\\","
            + "\\\"fields\\\":[{\\\"name\\\":\\\"x\\\",\\\"type\\\":\\\"int\\\"}]}\"}";

    private String registerSubject() {
        String subject = "del-" + UUID.randomUUID();
        given().contentType(CT_JSON).body(SCHEMA_V1).post("/ccompat/v7/subjects/{s}/versions", subject).then()
                .statusCode(200);
        return subject;
    }

    @Test
    public void testPermanentSubjectDeleteRefused() {
        String subject = registerSubject();
        // Soft delete is not governed by the switches
        given().delete("/ccompat/v7/subjects/{s}", subject).then().statusCode(200);

        given().delete("/ccompat/v7/subjects/{s}?permanent=true", subject).then().statusCode(405);

        // The soft-deleted subject is still there
        given().get("/ccompat/v7/subjects?deleted=true").then().statusCode(200).body("$", hasItem(subject));
    }

    @Test
    public void testPermanentSubjectDeleteRefusedBeforeOtherChecks() {
        // Never soft deleted: today this answers 404 "not deleted first"
        String subject = registerSubject();
        given().delete("/ccompat/v7/subjects/{s}?permanent=true", subject).then().statusCode(405);

        // Missing subject: today this answers 404
        given().delete("/ccompat/v7/subjects/{s}?permanent=true", "missing-" + UUID.randomUUID()).then()
                .statusCode(405);
    }

    @Test
    public void testPermanentVersionDeleteRefused() {
        String subject = registerSubject();
        given().delete("/ccompat/v7/subjects/{s}/versions/1", subject).then().statusCode(200);

        given().delete("/ccompat/v7/subjects/{s}/versions/1?permanent=true", subject).then().statusCode(405);

        // The soft-deleted version is still there
        given().get("/ccompat/v7/subjects/{s}/versions?deleted=true", subject).then().statusCode(200)
                .body("$", hasItem(1));
    }
}
