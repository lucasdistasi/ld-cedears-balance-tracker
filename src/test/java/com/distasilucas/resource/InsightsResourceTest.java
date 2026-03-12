package com.distasilucas.resource;

import com.distasilucas.model.response.insights.Balance;
import com.distasilucas.model.response.insights.CedearsInsightsResponse;
import com.distasilucas.model.response.insights.CurrentPrice;
import com.distasilucas.model.response.insights.LastDayPercentageChange;
import com.distasilucas.service.InsightsService;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InsightsResourceTest {

    @Mock
    private InsightsService insightsService;

    private InsightsResource insightsResource;

    @BeforeEach
    void setUp() {
        insightsResource = new InsightsResource(insightsService);
    }

    @Test
    void shouldReturnOkWithCedearsInsights() {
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

        when(insightsService.retrieveAllCedearsInsights()).thenReturn(expectedResponse);

        try (Response response = insightsResource.retrieveAllCedearsInsights()) {
            assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
            assertEquals(expectedResponse, response.getEntity());
        }

        verify(insightsService).retrieveAllCedearsInsights();
    }

    @Test
    void shouldReturnOkWithEmptyCedearsInsights() {
        when(insightsService.retrieveAllCedearsInsights()).thenReturn(Collections.emptyList());

        try (Response response = insightsResource.retrieveAllCedearsInsights()) {
            assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
            assertEquals(Collections.emptyList(), response.getEntity());
        }

        verify(insightsService).retrieveAllCedearsInsights();
    }
}