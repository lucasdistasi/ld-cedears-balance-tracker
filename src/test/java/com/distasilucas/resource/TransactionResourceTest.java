package com.distasilucas.resource;

import com.distasilucas.model.request.TransactionRequest;
import com.distasilucas.service.TransactionService;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.Month;
import java.util.Map;
import java.util.UUID;

import static com.distasilucas.model.TransactionType.BUY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class TransactionResourceTest {

    @Mock
    private TransactionService transactionService;
    private TransactionResource transactionResource;

    private static final String IDEMPOTENCY_KEY = "resource-test-key";

    @BeforeEach
    void setUp() {
        transactionResource = new TransactionResource(transactionService);
    }

    @Test
    void shouldReturnCreatedWhenTransactionIsValid() {
        TransactionRequest request = new TransactionRequest(
                "SPY",
                10L,
                BUY,
                new BigDecimal("100.00"),
                Map.of("tax", new BigDecimal("1.00")),
                UUID.randomUUID(),
                LocalDateTime.of(2026, Month.MARCH, 16, 13, 30)
        );

        try (Response response = transactionResource.saveTransaction(IDEMPOTENCY_KEY, request)) {
            assertEquals(Response.Status.CREATED.getStatusCode(), response.getStatus());
        }

        verify(transactionService).execute(IDEMPOTENCY_KEY, request);
    }
}
