package com.distasilucas.service.external;

import com.distasilucas.client.CedearsServiceClient;
import com.distasilucas.exception.ApiException;
import com.distasilucas.service.TestUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CedearsServiceTest {

    @Mock
    private CedearsServiceClient cedearsServiceClient;
    private CedearsService cedearsService;

    @BeforeEach
    void setup() {
        cedearsService = new CedearsService(cedearsServiceClient);
    }

    @Test
    void shouldReturnCedearByTicker() {
        var cedear = TestUtils.cedear();

        when(cedearsServiceClient.findById("SPY")).thenReturn(cedear);

        var result = cedearsService.findByTicker("SPY");

        assertEquals(cedear, result);
        verify(cedearsServiceClient).findById("SPY");
    }

    @Test
    void shouldThrowApiExceptionWhenTickerNotFound() {
        when(cedearsServiceClient.findById("IDK")).thenReturn(null);

        var exception = assertThrows(ApiException.class, () -> cedearsService.findByTicker("IDK"));

        assertEquals("Cedear [IDK] not found", exception.getMessage());
        verify(cedearsServiceClient).findById("IDK");
    }

    @Test
    void shouldReturnAllCedearsByTickers() {
        var cedears = List.of(TestUtils.cedear());
        var tickers = List.of("SPY");

        when(cedearsServiceClient.findAll(tickers)).thenReturn(cedears);

        var result = cedearsService.findAllByTickers(tickers);

        assertEquals(1, result.size());
        verify(cedearsServiceClient).findAll(tickers);
    }

    @Test
    void shouldReturnEmptyWhenRetrievingAllCedearsByTickers() {
        var tickers = List.of("SPY");

        when(cedearsServiceClient.findAll(tickers)).thenReturn(Collections.emptyList());

        var result = cedearsService.findAllByTickers(tickers);

        assertTrue(result.isEmpty());
        verify(cedearsServiceClient).findAll(tickers);
    }
}
