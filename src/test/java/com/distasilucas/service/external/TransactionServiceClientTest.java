package com.distasilucas.service.external;

import com.distasilucas.client.TransactionServiceApiClient;
import com.distasilucas.exception.ApiException;
import com.distasilucas.model.external.AveragePriceResponse;
import com.distasilucas.model.external.CedearCurrentPriceRequest;
import com.distasilucas.model.external.HistoricalAverageBuySellPriceResponse;
import com.distasilucas.model.external.HistoricalCedearSummaryResponse;
import com.distasilucas.model.external.HistoricalPnlResponse;
import com.distasilucas.model.external.PnlByCurrency;
import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.core.Response;
import org.jboss.resteasy.reactive.ClientWebApplicationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Map;

import static com.distasilucas.constants.Constants.TRANSACTION_SERVICE_HISTORICAL_SUMMARIES_ERROR_MESSAGE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionServiceClientTest {

    private static final Map<String, CedearCurrentPriceRequest> CURRENT_PRICES = Map.of(
            "SPY", new CedearCurrentPriceRequest(new BigDecimal("20920.00"), new BigDecimal("13.35")),
            "IWM", new CedearCurrentPriceRequest(new BigDecimal("46320.00"), new BigDecimal("29.74"))
    );
    private static final Map<String, HistoricalCedearSummaryResponse> HISTORICAL_SUMMARIES = Map.of(
            "SPY", new HistoricalCedearSummaryResponse(
                    new HistoricalAverageBuySellPriceResponse(
                            new AveragePriceResponse(new BigDecimal("45000"), new BigDecimal("30.50")),
                            new AveragePriceResponse(new BigDecimal("48000"), new BigDecimal("32.50"))
                    ),
                    new HistoricalPnlResponse(
                            new PnlByCurrency(new BigDecimal("3000"), "6.67", new BigDecimal("5000"), "11.11"),
                            new PnlByCurrency(new BigDecimal("2"), "6.56", new BigDecimal("3.73"), "12.23")
                    )
            ),
            "IWM", new HistoricalCedearSummaryResponse(
                    new HistoricalAverageBuySellPriceResponse(
                            new AveragePriceResponse(new BigDecimal("42000"), new BigDecimal("27.60")),
                            new AveragePriceResponse(new BigDecimal("45000"), new BigDecimal("29.10"))
                    ),
                    new HistoricalPnlResponse(
                            new PnlByCurrency(new BigDecimal("3000"), "7.14", new BigDecimal("2320"), "5.52"),
                            new PnlByCurrency(new BigDecimal("1.50"), "5.43", new BigDecimal("0.64"), "2.15")
                    )
            )
    );

    @Mock
    private TransactionServiceApiClient transactionServiceApiClientMock;

    private TransactionServiceClient transactionServiceClient;

    @BeforeEach
    void setup() {
        transactionServiceClient = new TransactionServiceClient(transactionServiceApiClientMock);
    }

    @Test
    void shouldReturnEmptyMapWhenCurrentPricesAreNull() {
        var result = transactionServiceClient.retrieveHistoricalSummary(null);

        assertEquals(Map.of(), result);
        verifyNoInteractions(transactionServiceApiClientMock);
    }

    @Test
    void shouldReturnEmptyMapWhenCurrentPricesAreEmpty() {
        var result = transactionServiceClient.retrieveHistoricalSummary(Map.of());

        assertEquals(Map.of(), result);
        verifyNoInteractions(transactionServiceApiClientMock);
    }

    @Test
    void shouldReturnHistoricalSummaries() {
        when(transactionServiceApiClientMock.retrieveHistoricalSummary(CURRENT_PRICES)).thenReturn(HISTORICAL_SUMMARIES);

        var result = transactionServiceClient.retrieveHistoricalSummary(CURRENT_PRICES);

        assertEquals(HISTORICAL_SUMMARIES, result);
        verify(transactionServiceApiClientMock).retrieveHistoricalSummary(CURRENT_PRICES);
    }

    @Test
    void shouldReturnNullWhenDownstreamHasNoContent() {
        when(transactionServiceApiClientMock.retrieveHistoricalSummary(CURRENT_PRICES)).thenReturn(null);

        var result = transactionServiceClient.retrieveHistoricalSummary(CURRENT_PRICES);

        assertNull(result);
        verify(transactionServiceApiClientMock).retrieveHistoricalSummary(CURRENT_PRICES);
    }

    @Test
    void shouldPreserveClientErrorStatus() {
        var clientException = new ClientWebApplicationException(Response.status(400).build());

        when(transactionServiceApiClientMock.retrieveHistoricalSummary(CURRENT_PRICES)).thenThrow(clientException);

        var exception = assertThrows(ApiException.class,
                () -> transactionServiceClient.retrieveHistoricalSummary(CURRENT_PRICES));

        assertEquals(TRANSACTION_SERVICE_HISTORICAL_SUMMARIES_ERROR_MESSAGE, exception.getMessage());
        assertEquals(Response.Status.BAD_REQUEST.getStatusCode(), exception.getStatusCode());
        assertInstanceOf(ClientWebApplicationException.class, exception.getCause());
        verify(transactionServiceApiClientMock).retrieveHistoricalSummary(CURRENT_PRICES);
    }

    @Test
    void shouldMapDownstreamServerErrorToBadGateway() {
        var clientException = new ClientWebApplicationException(Response.status(500).build());

        when(transactionServiceApiClientMock.retrieveHistoricalSummary(CURRENT_PRICES)).thenThrow(clientException);

        var exception = assertThrows(ApiException.class,
                () -> transactionServiceClient.retrieveHistoricalSummary(CURRENT_PRICES));

        assertEquals(Response.Status.BAD_GATEWAY.getStatusCode(), exception.getStatusCode());
        assertInstanceOf(ClientWebApplicationException.class, exception.getCause());
        verify(transactionServiceApiClientMock).retrieveHistoricalSummary(CURRENT_PRICES);
    }

    @Test
    void shouldMapUnknownDownstreamStatusToInternalServerError() {
        var clientException = new ClientWebApplicationException(Response.status(599).build());

        when(transactionServiceApiClientMock.retrieveHistoricalSummary(CURRENT_PRICES)).thenThrow(clientException);

        var exception = assertThrows(ApiException.class,
                () -> transactionServiceClient.retrieveHistoricalSummary(CURRENT_PRICES));

        assertEquals(Response.Status.INTERNAL_SERVER_ERROR.getStatusCode(), exception.getStatusCode());
        assertInstanceOf(ClientWebApplicationException.class, exception.getCause());
        verify(transactionServiceApiClientMock).retrieveHistoricalSummary(CURRENT_PRICES);
    }

    @Test
    void shouldMapProcessingExceptionToBadGateway() {
        var processingException = new ProcessingException("Connection refused");

        when(transactionServiceApiClientMock.retrieveHistoricalSummary(CURRENT_PRICES)).thenThrow(processingException);

        var exception = assertThrows(ApiException.class,
                () -> transactionServiceClient.retrieveHistoricalSummary(CURRENT_PRICES));

        assertEquals(TRANSACTION_SERVICE_HISTORICAL_SUMMARIES_ERROR_MESSAGE, exception.getMessage());
        assertEquals(Response.Status.BAD_GATEWAY.getStatusCode(), exception.getStatusCode());
        assertInstanceOf(ProcessingException.class, exception.getCause());
        verify(transactionServiceApiClientMock).retrieveHistoricalSummary(CURRENT_PRICES);
    }

    @Test
    void shouldMapUnexpectedExceptionToInternalServerError() {
        var unexpectedException = new IllegalStateException("Unexpected failure");

        when(transactionServiceApiClientMock.retrieveHistoricalSummary(CURRENT_PRICES)).thenThrow(unexpectedException);

        var exception = assertThrows(ApiException.class,
                () -> transactionServiceClient.retrieveHistoricalSummary(CURRENT_PRICES));

        assertEquals(TRANSACTION_SERVICE_HISTORICAL_SUMMARIES_ERROR_MESSAGE, exception.getMessage());
        assertEquals(Response.Status.INTERNAL_SERVER_ERROR.getStatusCode(), exception.getStatusCode());
        assertInstanceOf(IllegalStateException.class, exception.getCause());
        verify(transactionServiceApiClientMock).retrieveHistoricalSummary(CURRENT_PRICES);
    }
}
