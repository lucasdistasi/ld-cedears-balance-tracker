package com.distasilucas.resource;

import com.distasilucas.AbstractRedisIntegrationTest;
import com.distasilucas.entity.CedearEntity;
import com.distasilucas.repository.BrokerRepository;
import com.distasilucas.repository.CedearRepository;
import com.distasilucas.service.CacheService;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import static com.distasilucas.constants.Constants.CONSTRAINT_VIOLATION_DETAIL;
import static com.distasilucas.constants.Constants.PROBLEM_DETAILS_MEDIA_TYPE;
import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@QuarkusTest
class BrokerResourceIT extends AbstractRedisIntegrationTest {

    @Inject
    BrokerRepository brokerRepository;

    @Inject
    CedearRepository cedearRepository;

    @Inject
    CacheService cacheService;

    @Inject
    ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        QuarkusTransaction.requiringNew().run(() -> {
            cedearRepository.deleteAll();
            brokerRepository.deleteAll();
        });
    }

    @Test
    void shouldReturnOkWithBrokerById() {
        var requestBody = """
                {
                  "name": "Balanz"
                }
                """;

        // add broker
        var postResponse = given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post("/v1/brokers")
                .then()
                .extract()
                .response();

        var id = objectMapper.readTree(postResponse.asString()).get("id").asString();

        // retrieve broker
        var getResponse = given()
                .when()
                .get("/v1/brokers/" + id)
                .then()
                .extract()
                .response();

        var expectedJson = """
                {
                  "id": "%s",
                  "name": "BALANZ",
                  "canEdit": true,
                  "canDelete": true
                }
                """.formatted(id);

        assertEquals(201, postResponse.statusCode());
        assertEquals(200, getResponse.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(getResponse.asString()));
    }

    @Test
    void shouldReturnNotFoundWhenBrokerByIdDoesNotExist() {
        var nonExistentId = "00000000-0000-4000-8000-000000000099";
        var expectedJson = """
                {
                  "type": "about:blank",
                  "title": "Not Found",
                  "status": 404,
                  "errors": [
                    "Broker with id '%s' not found"
                  ],
                  "instance": "http://localhost:8081/v1/brokers/%s"
                }
                """.formatted(nonExistentId, nonExistentId);

        var getResponse = given()
                .when()
                .get("/v1/brokers/" + nonExistentId)
                .then()
                .extract()
                .response();

        assertEquals(404, getResponse.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, getResponse.getContentType());
        assertEquals("about:blank", objectMapper.readTree(getResponse.asString()).get("type").asString());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(getResponse.asString()));
    }

    @Test
    void shouldReturnBadRequestWhenFindingBrokerByInvalidUuid() {
        var expectedJson = """
                {
                  "type": "about:blank",
                  "title": "Invalid data",
                  "status": 400,
                  "detail": "%s",
                  "errors": [
                    "id must be a valid UUID"
                  ],
                  "instance": "http://localhost:8081/v1/brokers/invalid-uuid"
                }
                """.formatted(CONSTRAINT_VIOLATION_DETAIL);

        var getResponse = given()
                .when()
                .get("/v1/brokers/invalid-uuid")
                .then()
                .extract()
                .response();

        assertEquals(400, getResponse.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, getResponse.getContentType());
        assertEquals("about:blank", objectMapper.readTree(getResponse.asString()).get("type").asString());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(getResponse.asString()));
    }

    @Test
    void shouldReturnOkWithAllBrokers() {
        // add brokers
        var balanzPostResponse = given()
                .contentType(ContentType.JSON)
                .body("""
                        {
                          "name": "Balanz"
                        }
                        """)
                .when()
                .post("/v1/brokers")
                .then()
                .extract()
                .response();

        var iolPostResponse = given()
                .contentType(ContentType.JSON)
                .body("""
                        {
                          "name": "IOL"
                        }
                        """)
                .when()
                .post("/v1/brokers")
                .then()
                .extract()
                .response();

        var balanzId = objectMapper.readTree(balanzPostResponse.asString()).get("id").asString();
        var iolId = objectMapper.readTree(iolPostResponse.asString()).get("id").asString();

        // retrieve all brokers
        var getResponse = given()
                .when()
                .get("/v1/brokers")
                .then()
                .extract()
                .response();

        var expectedJson = """
                [
                  {
                    "id": "%s",
                    "name": "BALANZ",
                    "canEdit": true,
                    "canDelete": true
                  },
                  {
                    "id": "%s",
                    "name": "IOL",
                    "canEdit": true,
                    "canDelete": true
                  }
                ]
                """.formatted(balanzId, iolId);

        assertEquals(201, balanzPostResponse.statusCode());
        assertEquals(201, iolPostResponse.statusCode());
        assertEquals(200, getResponse.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(getResponse.asString()));
    }

    @Test
    void shouldReturnFreshEditAndDeleteCapabilitiesWhenCachedBrokerHasAssociatedCedears() {
        var requestBody = """
                {
                  "name": "Balanz"
                }
                """;
        var postResponse = given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post("/v1/brokers")
                .then()
                .extract()
                .response();
        var id = objectMapper.readTree(postResponse.asString()).get("id").asString();

        var initialListResponse = given().when().get("/v1/brokers").then().extract().response();
        assertTrue(objectMapper.readTree(initialListResponse.asString()).get(0).get("canEdit").asBoolean());
        assertTrue(objectMapper.readTree(initialListResponse.asString()).get(0).get("canDelete").asBoolean());

        var initialBrokerResponse = given().when().get("/v1/brokers/" + id).then().extract().response();
        assertTrue(objectMapper.readTree(initialBrokerResponse.asString()).get("canEdit").asBoolean());
        assertTrue(objectMapper.readTree(initialBrokerResponse.asString()).get("canDelete").asBoolean());

        QuarkusTransaction.requiringNew().run(() -> {
            var broker = brokerRepository.findById(java.util.UUID.fromString(id));
            cedearRepository.persist(new CedearEntity("SPY", 1L, broker));
        });
        cacheService.evictCachesOnCedearTransaction("SPY");

        var updatedListResponse = given().when().get("/v1/brokers").then().extract().response();
        var updatedBrokerResponse = objectMapper.readTree(updatedListResponse.asString()).get(0);

        assertFalse(updatedBrokerResponse.get("canEdit").asBoolean());
        assertFalse(updatedBrokerResponse.get("canDelete").asBoolean());

        var getByIdResponse = given().when().get("/v1/brokers/" + id).then().extract().response();
        var brokerByIdResponse = objectMapper.readTree(getByIdResponse.asString());
        assertFalse(brokerByIdResponse.get("canEdit").asBoolean());
        assertFalse(brokerByIdResponse.get("canDelete").asBoolean());
    }

    @Test
    void shouldReturnNoContentWithEmptyBrokerList() {
        var getResponse = given()
                .when()
                .get("/v1/brokers")
                .then()
                .extract()
                .response();

        assertEquals(204, getResponse.statusCode());
        assertEquals("", getResponse.asString());
    }


    @Test
    void shouldReturnCreatedWithSavedBroker() {
        var requestBody = """
                {
                  "name": "Balanz"
                }
                """;

        var postResponse = given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post("/v1/brokers")
                .then()
                .extract()
                .response();

        var id = objectMapper.readTree(postResponse.asString()).get("id").asString();
        var expectedJson = """
                {
                  "id": "%s",
                  "name": "BALANZ",
                  "canEdit": true,
                  "canDelete": true
                }
                """.formatted(id);

        assertEquals(201, postResponse.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(postResponse.asString()));
    }

    @Test
    void shouldReturnBadRequestWhenSavingBrokerWithEmptyName() {
        var requestBody = """
                {
                  "name": ""
                }
                """;
        var expectedJson = """
                {
                  "type": "about:blank",
                  "title": "Invalid data",
                  "status": 400,
                  "detail": "%s",
                  "errors": [
                    "Broker name must be between 1 and 32 characters",
                    "Broker name must not be empty"
                  ],
                  "instance": "http://localhost:8081/v1/brokers"
                }
                """.formatted(CONSTRAINT_VIOLATION_DETAIL);

        var postResponse = given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post("/v1/brokers")
                .then()
                .extract()
                .response();

        assertEquals(400, postResponse.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, postResponse.getContentType());
        assertEquals("about:blank", objectMapper.readTree(postResponse.asString()).get("type").asString());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(postResponse.asString()));
    }

    @Test
    void shouldReturnBadRequestWhenSavingBrokerWithNameOf33Characters() {
        var name = "A".repeat(33);
        var requestBody = """
                {
                  "name": "placeholder"
                }
                """.replace("placeholder", name);
        var expectedJson = """
                {
                  "type": "about:blank",
                  "title": "Invalid data",
                  "status": 400,
                  "detail": "%s",
                  "errors": [
                    "Broker name must be between 1 and 32 characters"
                  ],
                  "instance": "http://localhost:8081/v1/brokers"
                }
                """.formatted(CONSTRAINT_VIOLATION_DETAIL);

        var postResponse = given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post("/v1/brokers")
                .then()
                .extract()
                .response();

        assertEquals(400, postResponse.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, postResponse.getContentType());
        assertEquals("about:blank", objectMapper.readTree(postResponse.asString()).get("type").asString());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(postResponse.asString()));
    }

    @Test
    void shouldReturnBadRequestWhenSavingAlreadyExistingBroker() {
        var requestBody = """
                {
                  "name": "Balanz"
                }
                """;
        var expectedJson = """
                {
                  "type": "about:blank",
                  "title": "Conflict",
                  "status": 409,
                  "errors": [
                    "Broker with name Balanz already exists"
                  ],
                  "instance": "http://localhost:8081/v1/brokers"
                }
                """;

        // add broker
        given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post("/v1/brokers");

        // add the same broker again
        var postResponse = given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post("/v1/brokers")
                .then()
                .extract()
                .response();

        assertEquals(409, postResponse.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, postResponse.getContentType());
        assertEquals("about:blank", objectMapper.readTree(postResponse.asString()).get("type").asString());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(postResponse.asString()));
    }

    @Test
    void shouldReturnOkWithUpdatedBroker() {
        // add broker
        var postResponse = given()
                .contentType(ContentType.JSON)
                .body("""
                        {
                          "name": "Balanz"
                        }
                        """)
                .when()
                .post("/v1/brokers")
                .then()
                .extract()
                .response();

        var id = objectMapper.readTree(postResponse.asString()).get("id").asString();

        // update broker
        var putResponse = given()
                .contentType(ContentType.JSON)
                .body("""
                        {
                          "name": "IOL"
                        }
                        """)
                .when()
                .put("/v1/brokers/" + id)
                .then()
                .extract()
                .response();

        var expectedJson = """
                {
                  "id": "%s",
                  "name": "IOL",
                  "canEdit": true,
                  "canDelete": true
                }
                """.formatted(id);

        assertEquals(201, postResponse.statusCode());
        assertEquals(200, putResponse.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(putResponse.asString()));
    }

    @Test
    void shouldReturnOkWhenUpdatingBrokerWithoutChangingItsName() {
        var postResponse = given()
                .contentType(ContentType.JSON)
                .body("""
                        {
                          "name": "Balanz"
                        }
                        """)
                .when()
                .post("/v1/brokers")
                .then()
                .extract()
                .response();

        var id = objectMapper.readTree(postResponse.asString()).get("id").asString();

        var putResponse = given()
                .contentType(ContentType.JSON)
                .body("""
                        {
                          "name": "Balanz"
                        }
                        """)
                .when()
                .put("/v1/brokers/" + id)
                .then()
                .extract()
                .response();

        var expectedJson = """
                {
                  "id": "%s",
                  "name": "BALANZ",
                  "canEdit": true,
                  "canDelete": true
                }
                """.formatted(id);

        assertEquals(201, postResponse.statusCode());
        assertEquals(200, putResponse.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(putResponse.asString()));
    }

    @Test
    void shouldReturnOkWhenUpdatingBrokerWithAssociatedCedearsWithoutChangingItsName() {
        var postResponse = given()
                .contentType(ContentType.JSON)
                .body("""
                        {
                          "name": "Balanz"
                        }
                        """)
                .when()
                .post("/v1/brokers")
                .then()
                .extract()
                .response();

        var id = objectMapper.readTree(postResponse.asString()).get("id").asString();

        QuarkusTransaction.requiringNew().run(() -> {
            var broker = brokerRepository.findById(java.util.UUID.fromString(id));
            cedearRepository.persist(new CedearEntity("SPY", 1L, broker));
        });

        var putResponse = given()
                .contentType(ContentType.JSON)
                .body("""
                        {
                          "name": "BALANZ"
                        }
                        """)
                .when()
                .put("/v1/brokers/" + id)
                .then()
                .extract()
                .response();

        var expectedJson = """
                {
                  "id": "%s",
                  "name": "BALANZ",
                  "canEdit": false,
                  "canDelete": false
                }
                """.formatted(id);

        assertEquals(201, postResponse.statusCode());
        assertEquals(200, putResponse.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(putResponse.asString()));
    }

    @Test
    void shouldReturnNotFoundWhenUpdatingNonExistentBroker() {
        var nonExistentId = "00000000-0000-4000-8000-000000000099";
        var requestBody = """
                {
                  "name": "Balanz"
                }
                """;
        var expectedJson = """
                {
                  "type": "about:blank",
                  "title": "Not Found",
                  "status": 404,
                  "errors": [
                    "Broker with id '%s' not found"
                  ],
                  "instance": "http://localhost:8081/v1/brokers/%s"
                }
                """.formatted(nonExistentId, nonExistentId);

        var putResponse = given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .put("/v1/brokers/" + nonExistentId)
                .then()
                .extract()
                .response();

        assertEquals(404, putResponse.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, putResponse.getContentType());
        assertEquals("about:blank", objectMapper.readTree(putResponse.asString()).get("type").asString());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(putResponse.asString()));
    }

    @Test
    void shouldReturnBadRequestWhenUpdatingBrokerWithInvalidUuid() {
        var requestBody = """
                {
                  "name": "Balanz"
                }
                """;
        var expectedJson = """
                {
                  "type": "about:blank",
                  "title": "Invalid data",
                  "status": 400,
                  "detail": "%s",
                  "errors": [
                    "id must be a valid UUID"
                  ],
                  "instance": "http://localhost:8081/v1/brokers/invalid-uuid"
                }
                """.formatted(CONSTRAINT_VIOLATION_DETAIL);

        var putResponse = given()
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .put("/v1/brokers/invalid-uuid")
                .then()
                .extract()
                .response();

        assertEquals(400, putResponse.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, putResponse.getContentType());
        assertEquals("about:blank", objectMapper.readTree(putResponse.asString()).get("type").asString());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(putResponse.asString()));
    }

    @Test
    void shouldReturnBadRequestWhenUpdatingBrokerWithAlreadyExistingName() {
        // add brokers
        var balanzPostResponse = given()
                .contentType(ContentType.JSON)
                .body("""
                        {
                          "name": "Balanz"
                        }
                        """)
                .when()
                .post("/v1/brokers")
                .then()
                .extract()
                .response();

        given()
                .contentType(ContentType.JSON)
                .body("""
                        {
                          "name": "IOL"
                        }
                        """)
                .when()
                .post("/v1/brokers");

        var balanzId = objectMapper.readTree(balanzPostResponse.asString()).get("id").asString();
        var expectedJson = """
                {
                  "type": "about:blank",
                  "title": "Conflict",
                  "status": 409,
                  "errors": [
                    "Broker with name iol already exists"
                  ],
                  "instance": "http://localhost:8081/v1/brokers/%s"
                }
                """.formatted(balanzId);

        // Update Balanz with IOL's name using different capitalization.
        var putResponse = given()
                .contentType(ContentType.JSON)
                .body("""
                        {
                          "name": "iol"
                        }
                        """)
                .when()
                .put("/v1/brokers/" + balanzId)
                .then()
                .extract()
                .response();

        assertEquals(409, putResponse.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, putResponse.getContentType());
        assertEquals("about:blank", objectMapper.readTree(putResponse.asString()).get("type").asString());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(putResponse.asString()));
    }

    @Test
    void shouldReturnNoContentWhenDeletingBroker() {
        // add broker
        var postResponse = given()
                .contentType(ContentType.JSON)
                .body("""
                        {
                          "name": "Balanz"
                        }
                        """)
                .when()
                .post("/v1/brokers")
                .then()
                .extract()
                .response();

        var id = objectMapper.readTree(postResponse.asString()).get("id").asString();

        // delete broker
        var deleteResponse = given()
                .when()
                .delete("/v1/brokers/" + id)
                .then()
                .extract()
                .response();

        assertEquals(201, postResponse.statusCode());
        assertEquals(204, deleteResponse.statusCode());
        assertEquals("", deleteResponse.asString());
    }

    @Test
    void shouldReturnBadRequestWhenDeletingBrokerWithInvalidUuid() {
        var expectedJson = """
                {
                  "type": "about:blank",
                  "title": "Invalid data",
                  "status": 400,
                  "detail": "%s",
                  "errors": [
                    "id must be a valid UUID"
                  ],
                  "instance": "http://localhost:8081/v1/brokers/invalid-uuid"
                }
                """.formatted(CONSTRAINT_VIOLATION_DETAIL);

        var deleteResponse = given()
                .when()
                .delete("/v1/brokers/invalid-uuid")
                .then()
                .extract()
                .response();

        assertEquals(400, deleteResponse.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, deleteResponse.getContentType());
        assertEquals("about:blank", objectMapper.readTree(deleteResponse.asString()).get("type").asString());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(deleteResponse.asString()));
    }

    @Test
    void shouldReturnConflictWhenDeletingBrokerWithAssociatedCedears() {
        var postResponse = given()
                .contentType(ContentType.JSON)
                .body("""
                        {
                          "name": "Balanz"
                        }
                        """)
                .when()
                .post("/v1/brokers")
                .then()
                .extract()
                .response();

        var id = objectMapper.readTree(postResponse.asString()).get("id").asString();

        QuarkusTransaction.requiringNew().run(() -> {
            var broker = brokerRepository.findById(java.util.UUID.fromString(id));
            cedearRepository.persist(new CedearEntity("SPY", 1L, broker));
        });

        var expectedJson = """
                {
                  "type": "about:blank",
                  "title": "Conflict",
                  "status": 409,
                  "detail": "Broker has associated cedears",
                  "errors": [
                    "Cannot delete broker"
                  ],
                  "instance": "http://localhost:8081/v1/brokers/%s"
                }
                """.formatted(id);

        var deleteResponse = given()
                .when()
                .delete("/v1/brokers/" + id)
                .then()
                .extract()
                .response();

        assertEquals(201, postResponse.statusCode());
        assertEquals(409, deleteResponse.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, deleteResponse.getContentType());
        assertEquals("about:blank", objectMapper.readTree(deleteResponse.asString()).get("type").asString());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(deleteResponse.asString()));
    }

    @Test
    void shouldReturnConflictWhenUpdatingBrokerWithAssociatedCedears() {
        var postResponse = given()
                .contentType(ContentType.JSON)
                .body("""
                        {
                          "name": "Balanz"
                        }
                        """)
                .when()
                .post("/v1/brokers")
                .then()
                .extract()
                .response();

        var id = objectMapper.readTree(postResponse.asString()).get("id").asString();

        QuarkusTransaction.requiringNew().run(() -> {
            var broker = brokerRepository.findById(java.util.UUID.fromString(id));
            cedearRepository.persist(new CedearEntity("SPY", 1L, broker));
        });

        var expectedJson = """
                {
                  "type": "about:blank",
                  "title": "Conflict",
                  "status": 409,
                  "detail": "Broker has associated cedears",
                  "errors": [
                    "Cannot update broker"
                  ],
                  "instance": "http://localhost:8081/v1/brokers/%s"
                }
                """.formatted(id);

        var putResponse = given()
                .contentType(ContentType.JSON)
                .body("""
                        {
                          "name": "IOL"
                        }
                        """)
                .when()
                .put("/v1/brokers/" + id)
                .then()
                .extract()
                .response();

        assertEquals(201, postResponse.statusCode());
        assertEquals(409, putResponse.statusCode());
        assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, putResponse.getContentType());
        assertEquals("about:blank", objectMapper.readTree(putResponse.asString()).get("type").asString());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(putResponse.asString()));
    }
}
