package com.distasilucas.service.external;

import com.distasilucas.client.CedearsServiceApiClient;
import com.distasilucas.exception.ApiException;
import com.distasilucas.service.TestUtils;
import jakarta.ws.rs.NotFoundException;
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
class CedearsServiceClientTest {

    @Mock
    private CedearsServiceApiClient cedearsServiceApiClientMock;
    private CedearsServiceClient cedearsServiceClient;

    @BeforeEach
    void setup() {
        cedearsServiceClient = new CedearsServiceClient(cedearsServiceApiClientMock);
    }

    @Test
    void shouldReturnCedearByTicker() {
        var cedear = TestUtils.cedear();

        when(cedearsServiceApiClientMock.findById("SPY")).thenReturn(cedear);

        var result = cedearsServiceClient.findByTicker("SPY");

        assertEquals(cedear, result);
        verify(cedearsServiceApiClientMock).findById("SPY");
    }

    @Test
    void shouldThrowNotFoundExceptionWhenTickerNotFound() {
        when(cedearsServiceApiClientMock.findById("IDK")).thenReturn(null);

        var exception = assertThrows(NotFoundException.class, () -> cedearsServiceClient.findByTicker("IDK"));

        assertEquals("Cedear [IDK] not found", exception.getMessage());
        verify(cedearsServiceApiClientMock).findById("IDK");
    }

    @Test
    void shouldReturnAllCedearsByTickers() {
        var cedears = List.of(TestUtils.cedear());
        var tickers = List.of("SPY");

        when(cedearsServiceApiClientMock.findAll(tickers)).thenReturn(cedears);

        var result = cedearsServiceClient.findAllByTickers(tickers);

        assertEquals(1, result.size());
        verify(cedearsServiceApiClientMock).findAll(tickers);
    }

    @Test
    void shouldReturnEmptyWhenRetrievingAllCedearsByTickers() {
        var tickers = List.of("SPY");

        when(cedearsServiceApiClientMock.findAll(tickers)).thenReturn(Collections.emptyList());

        var result = cedearsServiceClient.findAllByTickers(tickers);

        assertTrue(result.isEmpty());
        verify(cedearsServiceApiClientMock).findAll(tickers);
    }
}
