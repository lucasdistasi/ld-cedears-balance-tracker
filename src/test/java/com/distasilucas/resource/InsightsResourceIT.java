package com.distasilucas.resource;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.distasilucas.model.response.insights.Balance;
import com.distasilucas.model.response.insights.CedearsInsightsResponse;
import com.distasilucas.model.response.insights.CurrentPrice;
import com.distasilucas.model.response.insights.LastDayPercentageChange;
import com.distasilucas.service.InsightsService;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@QuarkusTest
@TestProfile(NoInfraProfile.class)
class InsightsResourceIT {

    @InjectMock
    InsightsService insightsService;

    @Inject
    ObjectMapper objectMapper;

    @Test
    void shouldReturnOkWithCedearsInsights() throws Exception {
        var expectedResponse = List.of(
                new CedearsInsightsResponse(
                        "SPY",
                        20L,
                        100.0,
                        new Balance("1000000.00", "660.00"),
                        new CurrentPrice("50000", "33"),
                        new LastDayPercentageChange(1.25, 0.75),
                        20L
                )
        );
        var expectedJson = objectMapper.writeValueAsString(expectedResponse);

        when(insightsService.retrieveAllCedearsInsights()).thenReturn(expectedResponse);

        var actualJson = given()
                .when()
                .get("/api/v1/insights/cedears")
                .then()
                .statusCode(200)
                .extract()
                .asString();

        assertEquals(objectMapper.readTree(expectedJson), objectMapper.readTree(actualJson));
        verify(insightsService).retrieveAllCedearsInsights();
    }

    @Test
    void shouldReturnOkWithEmptyCedearsInsights() throws Exception {
        when(insightsService.retrieveAllCedearsInsights()).thenReturn(Collections.emptyList());

        var actualJson = given()
                .when()
                .get("/api/v1/insights/cedears")
                .then()
                .statusCode(200)
                .extract()
                .asString();

        assertEquals(objectMapper.readTree("[]"), objectMapper.readTree(actualJson));
        verify(insightsService).retrieveAllCedearsInsights();
    }
}
