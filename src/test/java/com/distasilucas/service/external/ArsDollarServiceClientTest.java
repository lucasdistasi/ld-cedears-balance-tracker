package com.distasilucas.service.external;

import com.distasilucas.client.ArsDollarServiceApiClient;
import com.distasilucas.exception.ApiException;
import com.distasilucas.model.external.DollarResponse;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ArsDollarServiceClientTest {

    @Mock
    private ArsDollarServiceApiClient arsDollarServiceApiClientMock;

    private ArsDollarServiceClient arsDollarServiceClient;

    @BeforeEach
    void setup() {
        arsDollarServiceClient = new ArsDollarServiceClient(arsDollarServiceApiClientMock);
    }

    @Test
    void shouldReturnCclMidPriceForDate() {
        var date = LocalDate.of(2026, 8, 22);
        var response = new DollarResponse("CCL", "2026-08-22", new BigDecimal("1450.00"), new BigDecimal("1450.00"));

        when(arsDollarServiceApiClientMock.retrieveDollarPrice("2026-08-22", "CCL")).thenReturn(response);

        var result = arsDollarServiceClient.findCclMidPriceByDate(date);

        assertEquals(0, new BigDecimal("1450.00").compareTo(result));
        verify(arsDollarServiceApiClientMock).retrieveDollarPrice("2026-08-22", "CCL");
    }

    @Test
    void shouldComputeMidPriceFromBuyAndSell() {
        var date = LocalDate.of(2026, 8, 22);
        var response = new DollarResponse("CCL", "2026-08-22", new BigDecimal("1440.00"), new BigDecimal("1460.00"));

        when(arsDollarServiceApiClientMock.retrieveDollarPrice("2026-08-22", "CCL")).thenReturn(response);

        var result = arsDollarServiceClient.findCclMidPriceByDate(date);

        assertEquals(0, new BigDecimal("1450.00").compareTo(result));
        verify(arsDollarServiceApiClientMock).retrieveDollarPrice("2026-08-22", "CCL");
    }

    @Test
    void shouldThrowBadGatewayWhenResponseIsNull() {
        var date = LocalDate.of(2026, 8, 22);

        when(arsDollarServiceApiClientMock.retrieveDollarPrice("2026-08-22", "CCL")).thenReturn(null);

        var exception = assertThrows(ApiException.class, () -> arsDollarServiceClient.findCclMidPriceByDate(date));

        assertEquals(Response.Status.BAD_GATEWAY.getStatusCode(), exception.getStatusCode());
        assertEquals("CCL price not available for date 2026-08-22", exception.getMessage());
        verify(arsDollarServiceApiClientMock).retrieveDollarPrice("2026-08-22", "CCL");
    }

    @Test
    void shouldThrowBadGatewayWhenBuyPriceIsNull() {
        var date = LocalDate.of(2026, 8, 22);
        var response = new DollarResponse("CCL", "2026-08-22", null, new BigDecimal("1450.00"));

        when(arsDollarServiceApiClientMock.retrieveDollarPrice("2026-08-22", "CCL")).thenReturn(response);

        var exception = assertThrows(ApiException.class, () -> arsDollarServiceClient.findCclMidPriceByDate(date));

        assertEquals(Response.Status.BAD_GATEWAY.getStatusCode(), exception.getStatusCode());
        assertEquals("CCL price not available for date 2026-08-22", exception.getMessage());
        verify(arsDollarServiceApiClientMock).retrieveDollarPrice("2026-08-22", "CCL");
    }

    @Test
    void shouldThrowBadGatewayWhenSellPriceIsNull() {
        var date = LocalDate.of(2026, 8, 22);
        var response = new DollarResponse("CCL", "2026-08-22", new BigDecimal("1450.00"), null);

        when(arsDollarServiceApiClientMock.retrieveDollarPrice("2026-08-22", "CCL")).thenReturn(response);

        var exception = assertThrows(ApiException.class, () -> arsDollarServiceClient.findCclMidPriceByDate(date));

        assertEquals(Response.Status.BAD_GATEWAY.getStatusCode(), exception.getStatusCode());
        assertEquals("CCL price not available for date 2026-08-22", exception.getMessage());
        verify(arsDollarServiceApiClientMock).retrieveDollarPrice("2026-08-22", "CCL");
    }

    @Test
    void shouldThrowNotFoundWhenCclPriceNotFound() {
        var date = LocalDate.of(2026, 8, 22);
        var clientException = new ClientWebApplicationException(Response.status(404).build());

        when(arsDollarServiceApiClientMock.retrieveDollarPrice("2026-08-22", "CCL")).thenThrow(clientException);

        var exception = assertThrows(ApiException.class, () -> arsDollarServiceClient.findCclMidPriceByDate(date));

        assertEquals(Response.Status.NOT_FOUND.getStatusCode(), exception.getStatusCode());
        assertEquals("CCL price not found for date 2026-08-22", exception.getMessage());
        verify(arsDollarServiceApiClientMock).retrieveDollarPrice("2026-08-22", "CCL");
    }

    @Test
    void shouldPropagateClientErrorFromDollarPriceRequest() {
        var date = LocalDate.of(2026, 8, 22);
        var clientException = new ClientWebApplicationException(Response.status(400).build());

        when(arsDollarServiceApiClientMock.retrieveDollarPrice("2026-08-22", "CCL")).thenThrow(clientException);

        var exception = assertThrows(ApiException.class, () -> arsDollarServiceClient.findCclMidPriceByDate(date));

        assertEquals(Response.Status.BAD_REQUEST.getStatusCode(), exception.getStatusCode());
        assertEquals("Unable to retrieve CCL price", exception.getMessage());
        verify(arsDollarServiceApiClientMock).retrieveDollarPrice("2026-08-22", "CCL");
    }

    @Test
    void shouldThrowBadGatewayWhenDollarPriceDownstreamServerError() {
        var date = LocalDate.of(2026, 8, 22);
        var clientException = new ClientWebApplicationException(Response.status(500).build());

        when(arsDollarServiceApiClientMock.retrieveDollarPrice("2026-08-22", "CCL")).thenThrow(clientException);

        var exception = assertThrows(ApiException.class, () -> arsDollarServiceClient.findCclMidPriceByDate(date));

        assertEquals(Response.Status.BAD_GATEWAY.getStatusCode(), exception.getStatusCode());
        assertEquals("Unable to retrieve CCL price", exception.getMessage());
        verify(arsDollarServiceApiClientMock).retrieveDollarPrice("2026-08-22", "CCL");
    }

    @Test
    void shouldThrowInternalServerErrorWhenDollarPriceStatusIsUnknown() {
        var date = LocalDate.of(2026, 8, 22);
        var clientException = new ClientWebApplicationException(Response.status(599).build());

        when(arsDollarServiceApiClientMock.retrieveDollarPrice("2026-08-22", "CCL")).thenThrow(clientException);

        var exception = assertThrows(ApiException.class, () -> arsDollarServiceClient.findCclMidPriceByDate(date));

        assertEquals(Response.Status.INTERNAL_SERVER_ERROR.getStatusCode(), exception.getStatusCode());
        assertEquals("Unable to retrieve CCL price", exception.getMessage());
        assertInstanceOf(ClientWebApplicationException.class, exception.getCause());
        verify(arsDollarServiceApiClientMock).retrieveDollarPrice("2026-08-22", "CCL");
    }

    @Test
    void shouldThrowBadGatewayWhenDollarPriceProcessingException() {
        var date = LocalDate.of(2026, 8, 22);
        var processingException = new ProcessingException("Connection refused");

        when(arsDollarServiceApiClientMock.retrieveDollarPrice("2026-08-22", "CCL")).thenThrow(processingException);

        var exception = assertThrows(ApiException.class, () -> arsDollarServiceClient.findCclMidPriceByDate(date));

        assertEquals(Response.Status.BAD_GATEWAY.getStatusCode(), exception.getStatusCode());
        assertEquals("Unable to retrieve CCL price", exception.getMessage());
        assertInstanceOf(ProcessingException.class, exception.getCause());
        verify(arsDollarServiceApiClientMock).retrieveDollarPrice("2026-08-22", "CCL");
    }

    @Test
    void shouldThrowInternalServerErrorWhenDollarPriceGenericException() {
        var date = LocalDate.of(2026, 8, 22);
        var genericException = new RuntimeException("Something went wrong");

        when(arsDollarServiceApiClientMock.retrieveDollarPrice("2026-08-22", "CCL")).thenThrow(genericException);

        var exception = assertThrows(ApiException.class, () -> arsDollarServiceClient.findCclMidPriceByDate(date));

        assertEquals(Response.Status.INTERNAL_SERVER_ERROR.getStatusCode(), exception.getStatusCode());
        assertEquals("Unable to retrieve CCL price", exception.getMessage());
        verify(arsDollarServiceApiClientMock).retrieveDollarPrice("2026-08-22", "CCL");
    }
}
