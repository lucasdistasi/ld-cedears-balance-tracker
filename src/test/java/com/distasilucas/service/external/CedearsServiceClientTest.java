package com.distasilucas.service.external;

import com.distasilucas.client.CedearsServiceApiClient;
import com.distasilucas.exception.ApiException;
import com.distasilucas.model.external.CedearPriceResponse;
import com.distasilucas.model.external.CedearSummaryResponse;
import com.distasilucas.model.external.CedearTopGainerResponse;
import com.distasilucas.service.TestUtils;
import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.core.Response;
import org.jboss.resteasy.reactive.ClientWebApplicationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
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

        when(cedearsServiceApiClientMock.findByTicker("SPY")).thenReturn(cedear);

        var result = cedearsServiceClient.findByTicker("SPY");

        assertEquals(cedear, result);
        verify(cedearsServiceApiClientMock).findByTicker("SPY");
    }

    @Test
    void shouldThrowApiExceptionWhenTickerNotFound() {
        var clientException = new ClientWebApplicationException(Response.status(404).build());

        when(cedearsServiceApiClientMock.findByTicker("IDK")).thenThrow(clientException);

        var exception = assertThrows(ApiException.class, () -> cedearsServiceClient.findByTicker("IDK"));

        assertEquals("Cedear 'IDK' not found", exception.getMessage());
        assertEquals(Response.Status.NOT_FOUND.getStatusCode(), exception.getStatusCode());
        assertInstanceOf(ClientWebApplicationException.class, exception.getCause());
        verify(cedearsServiceApiClientMock).findByTicker("IDK");
    }

    @Test
    void shouldThrowBadGatewayWhenFindByTickerDownstreamServerError() {
        var clientException = new ClientWebApplicationException(Response.status(500).build());

        when(cedearsServiceApiClientMock.findByTicker("SPY")).thenThrow(clientException);

        var exception = assertThrows(ApiException.class, () -> cedearsServiceClient.findByTicker("SPY"));

        assertEquals("Unable to retrieve cedear", exception.getMessage());
        assertEquals(Response.Status.BAD_GATEWAY.getStatusCode(), exception.getStatusCode());
        assertInstanceOf(ClientWebApplicationException.class, exception.getCause());
        verify(cedearsServiceApiClientMock).findByTicker("SPY");
    }

    @Test
    void shouldThrowApiExceptionWhenFindByTickerProcessingException() {
        var processingException = new ProcessingException("Connection refused");

        when(cedearsServiceApiClientMock.findByTicker("SPY")).thenThrow(processingException);

        var exception = assertThrows(ApiException.class, () -> cedearsServiceClient.findByTicker("SPY"));

        assertEquals("Unable to retrieve cedear", exception.getMessage());
        assertEquals(Response.Status.BAD_GATEWAY.getStatusCode(), exception.getStatusCode());
        assertInstanceOf(ProcessingException.class, exception.getCause());
        verify(cedearsServiceApiClientMock).findByTicker("SPY");
    }

    @Test
    void shouldThrowApiExceptionWhenFindByTickerGenericException() {
        var genericException = new RuntimeException("Something went wrong");

        when(cedearsServiceApiClientMock.findByTicker("SPY")).thenThrow(genericException);

        var exception = assertThrows(ApiException.class, () -> cedearsServiceClient.findByTicker("SPY"));

        assertEquals("Unable to retrieve cedear", exception.getMessage());
        assertEquals(Response.Status.INTERNAL_SERVER_ERROR.getStatusCode(), exception.getStatusCode());
        assertInstanceOf(RuntimeException.class, exception.getCause());
        verify(cedearsServiceApiClientMock).findByTicker("SPY");
    }

    @Test
    void shouldReturnAllCedearsByTickers() {
        var cedears = List.of(TestUtils.cedear());
        var tickers = List.of("SPY");

        when(cedearsServiceApiClientMock.findAllByTicker(tickers)).thenReturn(cedears);

        var result = cedearsServiceClient.findAllByTickers(tickers);

        assertEquals(1, result.size());
        verify(cedearsServiceApiClientMock).findAllByTicker(tickers);
    }

    @Test
    void shouldReturnEmptyWhenRetrievingAllCedearsByTickers() {
        var tickers = List.of("SPY");

        when(cedearsServiceApiClientMock.findAllByTicker(tickers)).thenReturn(Collections.emptyList());

        var result = cedearsServiceClient.findAllByTickers(tickers);

        assertTrue(result.isEmpty());
        verify(cedearsServiceApiClientMock).findAllByTicker(tickers);
    }

    @Test
    void shouldThrowApiExceptionWhenFindAllByTickersClientError() {
        var tickers = List.of("SPY");
        var clientException = new ClientWebApplicationException(Response.status(400).build());

        when(cedearsServiceApiClientMock.findAllByTicker(tickers)).thenThrow(clientException);

        var exception = assertThrows(ApiException.class, () -> cedearsServiceClient.findAllByTickers(tickers));

        assertEquals("Unable to retrieve cedears", exception.getMessage());
        assertEquals(Response.Status.BAD_REQUEST.getStatusCode(), exception.getStatusCode());
        assertInstanceOf(ClientWebApplicationException.class, exception.getCause());
        verify(cedearsServiceApiClientMock).findAllByTicker(tickers);
    }

    @Test
    void shouldThrowBadGatewayWhenFindAllByTickersDownstreamServerError() {
        var tickers = List.of("SPY");
        var clientException = new ClientWebApplicationException(Response.status(500).build());

        when(cedearsServiceApiClientMock.findAllByTicker(tickers)).thenThrow(clientException);

        var exception = assertThrows(ApiException.class, () -> cedearsServiceClient.findAllByTickers(tickers));

        assertEquals("Unable to retrieve cedears", exception.getMessage());
        assertEquals(Response.Status.BAD_GATEWAY.getStatusCode(), exception.getStatusCode());
        assertInstanceOf(ClientWebApplicationException.class, exception.getCause());
        verify(cedearsServiceApiClientMock).findAllByTicker(tickers);
    }

    @Test
    void shouldThrowApiExceptionWhenFindAllByTickersProcessingException() {
        var tickers = List.of("SPY");
        var processingException = new ProcessingException("Connection refused");

        when(cedearsServiceApiClientMock.findAllByTicker(tickers)).thenThrow(processingException);

        var exception = assertThrows(ApiException.class, () -> cedearsServiceClient.findAllByTickers(tickers));

        assertEquals("Unable to retrieve cedears", exception.getMessage());
        assertEquals(Response.Status.BAD_GATEWAY.getStatusCode(), exception.getStatusCode());
        assertInstanceOf(ProcessingException.class, exception.getCause());
        verify(cedearsServiceApiClientMock).findAllByTicker(tickers);
    }

    @Test
    void shouldThrowApiExceptionWhenFindAllByTickersGenericException() {
        var tickers = List.of("SPY");
        var genericException = new RuntimeException("Something went wrong");

        when(cedearsServiceApiClientMock.findAllByTicker(tickers)).thenThrow(genericException);

        var exception = assertThrows(ApiException.class, () -> cedearsServiceClient.findAllByTickers(tickers));

        assertEquals("Unable to retrieve cedears", exception.getMessage());
        assertEquals(Response.Status.INTERNAL_SERVER_ERROR.getStatusCode(), exception.getStatusCode());
        assertInstanceOf(RuntimeException.class, exception.getCause());
        verify(cedearsServiceApiClientMock).findAllByTicker(tickers);
    }

    @Test
    void shouldReturnTop24hGainer() {
        var arsGainer = new CedearSummaryResponse("SPY", new BigDecimal("50000"), new BigDecimal("1.25"), new BigDecimal("625"));
        var usdGainer = new CedearSummaryResponse("AAPL", new BigDecimal("33"), new BigDecimal("0.75"), new BigDecimal("0.25"));
        var topGainer = new CedearTopGainerResponse(arsGainer, usdGainer);
        var tickers = List.of("SPY", "AAPL");

        when(cedearsServiceApiClientMock.findTop24hGainer(tickers)).thenReturn(topGainer);

        var result = cedearsServiceClient.findTop24hGainer(tickers);

        assertEquals(topGainer, result);
        verify(cedearsServiceApiClientMock).findTop24hGainer(tickers);
    }

    @Test
    void shouldThrowApiExceptionWhenTop24hGainerClientWebApplicationException() {
        var tickers = List.of("SPY");
        var clientException = new ClientWebApplicationException(Response.status(404).build());

        when(cedearsServiceApiClientMock.findTop24hGainer(tickers)).thenThrow(clientException);

        var exception = assertThrows(ApiException.class, () -> cedearsServiceClient.findTop24hGainer(tickers));

        assertEquals("Unable to retrieve top 24h gainer", exception.getMessage());
        assertEquals(Response.Status.NOT_FOUND.getStatusCode(), exception.getStatusCode());
        assertInstanceOf(ClientWebApplicationException.class, exception.getCause());
        verify(cedearsServiceApiClientMock).findTop24hGainer(tickers);
    }

    @Test
    void shouldThrowBadGatewayWhenTop24hGainerDownstreamServerError() {
        var tickers = List.of("SPY");
        var clientException = new ClientWebApplicationException(Response.status(500).build());

        when(cedearsServiceApiClientMock.findTop24hGainer(tickers)).thenThrow(clientException);

        var exception = assertThrows(ApiException.class, () -> cedearsServiceClient.findTop24hGainer(tickers));

        assertEquals("Unable to retrieve top 24h gainer", exception.getMessage());
        assertEquals(Response.Status.BAD_GATEWAY.getStatusCode(), exception.getStatusCode());
        assertInstanceOf(ClientWebApplicationException.class, exception.getCause());
        verify(cedearsServiceApiClientMock).findTop24hGainer(tickers);
    }

    @Test
    void shouldThrowApiExceptionWhenTop24hGainerProcessingException() {
        var tickers = List.of("SPY");
        var processingException = new ProcessingException("Connection refused");

        when(cedearsServiceApiClientMock.findTop24hGainer(tickers)).thenThrow(processingException);

        var exception = assertThrows(ApiException.class, () -> cedearsServiceClient.findTop24hGainer(tickers));

        assertEquals("Unable to retrieve top 24h gainer", exception.getMessage());
        assertEquals(Response.Status.BAD_GATEWAY.getStatusCode(), exception.getStatusCode());
        assertInstanceOf(ProcessingException.class, exception.getCause());
        verify(cedearsServiceApiClientMock).findTop24hGainer(tickers);
    }

    @Test
    void shouldThrowApiExceptionWhenTop24hGainerGenericException() {
        var tickers = List.of("SPY");
        var genericException = new RuntimeException("Something went wrong");

        when(cedearsServiceApiClientMock.findTop24hGainer(tickers)).thenThrow(genericException);

        var exception = assertThrows(ApiException.class, () -> cedearsServiceClient.findTop24hGainer(tickers));

        assertEquals("Unable to retrieve top 24h gainer", exception.getMessage());
        assertEquals(Response.Status.INTERNAL_SERVER_ERROR.getStatusCode(), exception.getStatusCode());
        assertInstanceOf(RuntimeException.class, exception.getCause());
        verify(cedearsServiceApiClientMock).findTop24hGainer(tickers);
    }

    @Test
    void shouldReturnCedearPrices() {
        var tickers = List.of("SPY");
        var priceMap = Map.of(
                "SPY", new CedearPriceResponse(new BigDecimal("48660"), new BigDecimal("34.23"))
        );

        when(cedearsServiceApiClientMock.retrieveCedearPrices(tickers)).thenReturn(priceMap);

        var result = cedearsServiceClient.retrieveCedearPrices(tickers);

        assertEquals(priceMap, result);
        verify(cedearsServiceApiClientMock).retrieveCedearPrices(tickers);
    }

    @Test
    void shouldThrowApiExceptionWhenCedearPricesIsNull() {
        var tickers = List.of("SPY");

        when(cedearsServiceApiClientMock.retrieveCedearPrices(tickers)).thenReturn(null);

        var exception = assertThrows(ApiException.class, () -> cedearsServiceClient.retrieveCedearPrices(tickers));
        assertEquals("No prices found for provided tickers", exception.getMessage());
        verify(cedearsServiceApiClientMock).retrieveCedearPrices(tickers);
    }

    @Test
    void shouldThrowApiExceptionWhenCedearPricesIsEmpty() {
        var tickers = List.of("SPY");

        when(cedearsServiceApiClientMock.retrieveCedearPrices(tickers)).thenReturn(Collections.emptyMap());

        var exception = assertThrows(ApiException.class, () -> cedearsServiceClient.retrieveCedearPrices(tickers));
        assertEquals("No prices found for provided tickers", exception.getMessage());
        verify(cedearsServiceApiClientMock).retrieveCedearPrices(tickers);
    }

    @Test
    void shouldThrowApiExceptionWhenRetrieveCedearPricesClientError() {
        var tickers = List.of("SPY");
        var clientException = new ClientWebApplicationException(Response.status(400).build());

        when(cedearsServiceApiClientMock.retrieveCedearPrices(tickers)).thenThrow(clientException);

        var exception = assertThrows(ApiException.class, () -> cedearsServiceClient.retrieveCedearPrices(tickers));

        assertEquals("Unable to retrieve cedear prices", exception.getMessage());
        assertEquals(Response.Status.BAD_REQUEST.getStatusCode(), exception.getStatusCode());
        assertInstanceOf(ClientWebApplicationException.class, exception.getCause());
        verify(cedearsServiceApiClientMock).retrieveCedearPrices(tickers);
    }

    @Test
    void shouldThrowBadGatewayWhenRetrieveCedearPricesDownstreamServerError() {
        var tickers = List.of("SPY");
        var clientException = new ClientWebApplicationException(Response.status(500).build());

        when(cedearsServiceApiClientMock.retrieveCedearPrices(tickers)).thenThrow(clientException);

        var exception = assertThrows(ApiException.class, () -> cedearsServiceClient.retrieveCedearPrices(tickers));

        assertEquals("Unable to retrieve cedear prices", exception.getMessage());
        assertEquals(Response.Status.BAD_GATEWAY.getStatusCode(), exception.getStatusCode());
        assertInstanceOf(ClientWebApplicationException.class, exception.getCause());
        verify(cedearsServiceApiClientMock).retrieveCedearPrices(tickers);
    }

    @Test
    void shouldThrowApiExceptionWhenRetrieveCedearPricesProcessingException() {
        var tickers = List.of("SPY");
        var processingException = new ProcessingException("Connection refused");

        when(cedearsServiceApiClientMock.retrieveCedearPrices(tickers)).thenThrow(processingException);

        var exception = assertThrows(ApiException.class, () -> cedearsServiceClient.retrieveCedearPrices(tickers));

        assertEquals("Unable to retrieve cedear prices", exception.getMessage());
        assertEquals(Response.Status.BAD_GATEWAY.getStatusCode(), exception.getStatusCode());
        assertInstanceOf(ProcessingException.class, exception.getCause());
        verify(cedearsServiceApiClientMock).retrieveCedearPrices(tickers);
    }

    @Test
    void shouldThrowApiExceptionWhenRetrieveCedearPricesGenericException() {
        var tickers = List.of("SPY");
        var genericException = new RuntimeException("Something went wrong");

        when(cedearsServiceApiClientMock.retrieveCedearPrices(tickers)).thenThrow(genericException);

        var exception = assertThrows(ApiException.class, () -> cedearsServiceClient.retrieveCedearPrices(tickers));

        assertEquals("Unable to retrieve cedear prices", exception.getMessage());
        assertEquals(Response.Status.INTERNAL_SERVER_ERROR.getStatusCode(), exception.getStatusCode());
        assertInstanceOf(RuntimeException.class, exception.getCause());
        verify(cedearsServiceApiClientMock).retrieveCedearPrices(tickers);
    }

    @Test
    void shouldReturnCclMidPriceForDate() {
        var date = LocalDate.of(2026, 8, 22);
        var ccl = new BigDecimal("1450.00");

        when(cedearsServiceApiClientMock.retrieveCclMidPrice("2026-08-22")).thenReturn(ccl);

        var result = cedearsServiceClient.findCclMidPriceByDate(date);

        assertEquals(ccl, result);
        verify(cedearsServiceApiClientMock).retrieveCclMidPrice("2026-08-22");
    }

    @Test
    void shouldThrowBadGatewayWhenCclMidPriceIsNull() {
        var date = LocalDate.of(2026, 8, 22);

        when(cedearsServiceApiClientMock.retrieveCclMidPrice("2026-08-22")).thenReturn(null);

        var exception = assertThrows(ApiException.class, () -> cedearsServiceClient.findCclMidPriceByDate(date));

        assertEquals(Response.Status.BAD_GATEWAY.getStatusCode(), exception.getStatusCode());
        assertEquals("CCL price not available for date 2026-08-22", exception.getMessage());
        verify(cedearsServiceApiClientMock).retrieveCclMidPrice("2026-08-22");
    }

    @Test
    void shouldThrowBadGatewayWhenCclMidPriceIsZero() {
        var date = LocalDate.of(2026, 8, 22);

        when(cedearsServiceApiClientMock.retrieveCclMidPrice("2026-08-22")).thenReturn(BigDecimal.ZERO);

        var exception = assertThrows(ApiException.class, () -> cedearsServiceClient.findCclMidPriceByDate(date));

        assertEquals(Response.Status.BAD_GATEWAY.getStatusCode(), exception.getStatusCode());
        assertEquals("CCL price not available for date 2026-08-22", exception.getMessage());
        verify(cedearsServiceApiClientMock).retrieveCclMidPrice("2026-08-22");
    }

    @Test
    void shouldThrowBadGatewayWhenCclMidPriceIsNegative() {
        var date = LocalDate.of(2026, 8, 22);

        when(cedearsServiceApiClientMock.retrieveCclMidPrice("2026-08-22")).thenReturn(new BigDecimal("-1"));

        var exception = assertThrows(ApiException.class, () -> cedearsServiceClient.findCclMidPriceByDate(date));

        assertEquals(Response.Status.BAD_GATEWAY.getStatusCode(), exception.getStatusCode());
        assertEquals("CCL price not available for date 2026-08-22", exception.getMessage());
        verify(cedearsServiceApiClientMock).retrieveCclMidPrice("2026-08-22");
    }

    @Test
    void shouldThrowNotFoundWhenCclMidPriceNotFound() {
        var date = LocalDate.of(2026, 8, 22);
        var clientException = new ClientWebApplicationException(Response.status(404).build());

        when(cedearsServiceApiClientMock.retrieveCclMidPrice("2026-08-22")).thenThrow(clientException);

        var exception = assertThrows(ApiException.class, () -> cedearsServiceClient.findCclMidPriceByDate(date));

        assertEquals(Response.Status.NOT_FOUND.getStatusCode(), exception.getStatusCode());
        assertEquals("CCL price not found for date 2026-08-22", exception.getMessage());
        verify(cedearsServiceApiClientMock).retrieveCclMidPrice("2026-08-22");
    }

    @Test
    void shouldPropagateClientErrorFromCclMidPriceRequest() {
        var date = LocalDate.of(2026, 8, 22);
        var clientException = new ClientWebApplicationException(Response.status(400).build());

        when(cedearsServiceApiClientMock.retrieveCclMidPrice("2026-08-22")).thenThrow(clientException);

        var exception = assertThrows(ApiException.class, () -> cedearsServiceClient.findCclMidPriceByDate(date));

        assertEquals(Response.Status.BAD_REQUEST.getStatusCode(), exception.getStatusCode());
        assertEquals("Unable to retrieve CCL price", exception.getMessage());
        verify(cedearsServiceApiClientMock).retrieveCclMidPrice("2026-08-22");
    }

    @Test
    void shouldThrowBadGatewayWhenCclMidPriceDownstreamServerError() {
        var date = LocalDate.of(2026, 8, 22);
        var clientException = new ClientWebApplicationException(Response.status(500).build());

        when(cedearsServiceApiClientMock.retrieveCclMidPrice("2026-08-22")).thenThrow(clientException);

        var exception = assertThrows(ApiException.class, () -> cedearsServiceClient.findCclMidPriceByDate(date));

        assertEquals(Response.Status.BAD_GATEWAY.getStatusCode(), exception.getStatusCode());
        assertEquals("Unable to retrieve CCL price", exception.getMessage());
        verify(cedearsServiceApiClientMock).retrieveCclMidPrice("2026-08-22");
    }

    @Test
    void shouldThrowBadGatewayWhenCclMidPriceProcessingException() {
        var date = LocalDate.of(2026, 8, 22);
        var processingException = new ProcessingException("Connection refused");

        when(cedearsServiceApiClientMock.retrieveCclMidPrice("2026-08-22")).thenThrow(processingException);

        var exception = assertThrows(ApiException.class, () -> cedearsServiceClient.findCclMidPriceByDate(date));

        assertEquals(Response.Status.BAD_GATEWAY.getStatusCode(), exception.getStatusCode());
        assertEquals("Unable to retrieve CCL price", exception.getMessage());
        assertInstanceOf(ProcessingException.class, exception.getCause());
        verify(cedearsServiceApiClientMock).retrieveCclMidPrice("2026-08-22");
    }

    @Test
    void shouldThrowInternalServerErrorWhenCclMidPriceGenericException() {
        var date = LocalDate.of(2026, 8, 22);
        var genericException = new RuntimeException("Something went wrong");

        when(cedearsServiceApiClientMock.retrieveCclMidPrice("2026-08-22")).thenThrow(genericException);

        var exception = assertThrows(ApiException.class, () -> cedearsServiceClient.findCclMidPriceByDate(date));

        assertEquals(Response.Status.INTERNAL_SERVER_ERROR.getStatusCode(), exception.getStatusCode());
        assertEquals("Unable to retrieve CCL price", exception.getMessage());
        verify(cedearsServiceApiClientMock).retrieveCclMidPrice("2026-08-22");
    }
}
