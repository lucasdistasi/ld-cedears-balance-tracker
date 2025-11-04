package com.distasilucas.service;

import com.distasilucas.model.response.insights.Balance;
import com.distasilucas.model.response.insights.CedearsInsightsResponse;
import com.distasilucas.model.response.insights.CurrentPrice;
import com.distasilucas.model.response.insights.LastDayPercentageChange;
import com.distasilucas.service.external.CedearsServiceClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InsightsServiceTest {

    @Mock
    private CedearService cedearService;

    @Mock
    private CedearsServiceClient cedearsClient;

    private InsightsService service;

    @BeforeEach
    void setUp() {
        service = new InsightsService(cedearService, cedearsClient);
    }

    @Test
    void retrieveAllCedearsInsights_whenNoOwnedCedears_returnsEmptyList() {
        when(cedearService.findAll()).thenReturn(Collections.emptyList());

        List<CedearsInsightsResponse> result = service.retrieveAllCedearsInsights();

        assertTrue(result.isEmpty());
        verify(cedearService).findAll();
        verifyNoInteractions(cedearsClient);
    }

    @Test
    void retrieveAllCedearsInsights_withOneCedear_returnsSingleResponseWithCorrectValues() {
        var cedearEntity = TestUtils.cedearEntity();
        var cedear = TestUtils.cedear();
        var expected = new CedearsInsightsResponse(
                "SPY",
                20L,
                100,
                new Balance("1000000.00", "660.00"),
                new CurrentPrice("50000", "33"),
                new LastDayPercentageChange(1.25, 0.75),
                20L
        );

        when(cedearService.findAll()).thenReturn(List.of(cedearEntity));
        when(cedearsClient.findAllByTickers(Set.of("SPY"))).thenReturn(List.of(cedear));

        var result = service.retrieveAllCedearsInsights();

        assertEquals(List.of(expected), result);
        verify(cedearService).findAll();
        verify(cedearsClient).findAllByTickers(Set.of("SPY"));
    }

}