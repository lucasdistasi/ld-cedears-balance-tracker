package com.distasilucas.resource;

import com.distasilucas.entity.BrokerEntity;
import com.distasilucas.service.BrokerService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static com.distasilucas.constants.Constants.CONSTRAINT_VIOLATION_DETAIL;
import static com.distasilucas.service.TestUtils.BROKER_ID;
import static com.distasilucas.service.TestUtils.brokerEntity;
import static com.distasilucas.service.TestUtils.brokerRequest;
import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@QuarkusTest
@TestProfile(NoInfraProfile.class)
class BrokerResourceIT {

    @InjectMock
    BrokerService brokerService;

    @Inject
    ObjectMapper objectMapper;

    @Test
    void shouldReturnOkWithBrokerById() throws Exception {
        var expectedBroker = brokerEntity();
        var expectedJson = objectMapper.writeValueAsString(expectedBroker.toResponse());

        when(brokerService.findById(BROKER_ID)).thenReturn(expectedBroker);

        var response = given()
                .when()
                .get("/api/v1/brokers/" + BROKER_ID)
                .then()
                .extract()
                .response();

        assertEquals(200, response.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(response.asString()));
        verify(brokerService).findById(BROKER_ID);
    }

    @Test
    void shouldReturnOkWithAllBrokers() throws Exception {
        var expectedBrokers = List.of(brokerEntity());
        var expectedResponse = expectedBrokers.stream()
                .map(BrokerEntity::toResponse)
                .toList();
        var expectedJson = objectMapper.writeValueAsString(expectedResponse);

        when(brokerService.findAll()).thenReturn(expectedBrokers);

        var response = given()
                .when()
                .get("/api/v1/brokers")
                .then()
                .extract()
                .response();

        assertEquals(200, response.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(response.asString()));
        verify(brokerService).findAll();
    }

    @Test
    void shouldReturnNoContentWithEmptyBrokerList() {
        when(brokerService.findAll()).thenReturn(List.of());

        var response = given()
                .when()
                .get("/api/v1/brokers")
                .then()
                .extract()
                .response();

        assertEquals("", response.asString());
        assertEquals(204, response.statusCode());
        verify(brokerService).findAll();
    }

    @Test
    void shouldReturnCreatedWithSavedBroker() throws Exception {
        var request = brokerRequest();
        var bodyRequest = """
                {
                    "name": "Balanz"
                }
                """;
        var expectedBroker = brokerEntity();
        var expectedJson = objectMapper.writeValueAsString(expectedBroker.toResponse());

        when(brokerService.save(request)).thenReturn(expectedBroker);

        var response = given()
                .contentType(ContentType.JSON)
                .body(bodyRequest)
                .when()
                .post("/api/v1/brokers")
                .then()
                .extract()
                .response();

        assertEquals(201, response.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(response.asString()));
        verify(brokerService).save(request);
    }

    @Test
    void shouldReturnOkWithUpdatedBroker() throws Exception {
        var request = brokerRequest();
        var expectedBroker = brokerEntity();
        var expectedJson = objectMapper.writeValueAsString(expectedBroker.toResponse());

        when(brokerService.update(BROKER_ID, request)).thenReturn(expectedBroker);

        var response = given()
                .contentType(ContentType.JSON)
                .body(objectMapper.writeValueAsString(request))
                .when()
                .put("/api/v1/brokers/" + BROKER_ID)
                .then()
                .extract()
                .response();

        assertEquals(200, response.statusCode());
        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(response.asString()));
        verify(brokerService).update(BROKER_ID, request);
    }

    @Test
    void shouldReturnNoContentWhenDeletingBroker() {
        var response = given()
                .when()
                .delete("/api/v1/brokers/" + BROKER_ID)
                .then()
                .extract()
                .response();

        assertEquals(204, response.statusCode());
        verify(brokerService).deleteById(BROKER_ID);
    }

    @Test
    void shouldReturnBadRequestWhenSavingBrokerWithEmptyName() throws Exception {
        var bodyRequest = """
                {
                  "name": ""
                }
                """;

        var response = given()
                .contentType(ContentType.JSON)
                .body(bodyRequest)
                .when()
                .post("/api/v1/brokers")
                .then()
                .extract()
                .response();

        var error = objectMapper.readTree(response.asString());
        assertEquals(400, response.statusCode());
        assertEquals(400, error.get("status").asInt());
        assertEquals("Invalid data", error.get("title").asText());
        assertEquals(CONSTRAINT_VIOLATION_DETAIL, error.get("detail").asText());
        assertEquals("http://localhost:8081/api/v1/brokers", error.get("instance").asText());
        assertEquals(2, error.get("errors").size());
        var actualErrors = Set.of(
                error.get("errors").get(0).asText(),
                error.get("errors").get(1).asText()
        );
        var expectedErrors = Set.of(
                "Broker name must be between 1 and 32 characters",
                "Broker name must not be empty"
        );
        assertEquals(expectedErrors, actualErrors);
    }

    @Test
    void shouldReturnBadRequestWhenSavingBrokerWithNameOf33Characters() throws Exception {
        var name = "A".repeat(33);
        var bodyRequest = """
                {
                  "name": "longName"
                }
                """.replace("longName", name);

        var response = given()
                .contentType(ContentType.JSON)
                .body(bodyRequest)
                .when()
                .post("/api/v1/brokers")
                .then()
                .extract()
                .response();

        var error = objectMapper.readTree(response.asString());
        assertEquals(400, response.statusCode());
        assertEquals(400, error.get("status").asInt());
        assertEquals("Invalid data", error.get("title").asText());
        assertEquals(CONSTRAINT_VIOLATION_DETAIL, error.get("detail").asText());
        assertEquals("http://localhost:8081/api/v1/brokers", error.get("instance").asText());
        assertEquals(1, error.get("errors").size());
        assertEquals("Broker name must be between 1 and 32 characters", error.get("errors").get(0).asText());
    }
}