package com.distasilucas.service;

import com.distasilucas.exception.ApiException;
import com.distasilucas.repository.BrokerRepository;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static com.distasilucas.service.TestUtils.BROKER_ID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BrokerServiceTest {

    @Mock
    private BrokerRepository brokerRepositoryMock;
    private BrokerService brokerService;

    @BeforeEach
    void setup() {
        brokerService = new BrokerService(brokerRepositoryMock);
    }

    @Test
    void shouldReturnBrokerById() {
        var broker = TestUtils.brokerEntity();

        when(brokerRepositoryMock.findOptionalById(BROKER_ID)).thenReturn(Optional.of(broker));

        var result = brokerService.findById(BROKER_ID);

        assertEquals(broker, result);
        verify(brokerRepositoryMock).findOptionalById(BROKER_ID);
    }

    @Test
    void shouldThrowApiExceptionWhenBrokerNotFound() {
        when(brokerRepositoryMock.findOptionalById(BROKER_ID)).thenReturn(Optional.empty());

        var exception = assertThrows(ApiException.class, () -> brokerService.findById(BROKER_ID));

        assertEquals(Response.Status.NOT_FOUND.getStatusCode(), exception.getStatusCode());
        assertEquals("Broker with id [b1767d88-1f8f-4245-87fc-ac10cb2ffb6c] not found", exception.getMessage());
        verify(brokerRepositoryMock).findOptionalById(BROKER_ID);
    }

    @Test
    void shouldRetrieveAllBrokers() {
        var brokerEntity = TestUtils.brokerEntity();

        when(brokerRepositoryMock.findAllBrokers()).thenReturn(List.of(brokerEntity));

        var result = brokerService.findAll();

        assertEquals(1, result.size());
        assertEquals(List.of(brokerEntity), result);
        verify(brokerRepositoryMock).findAllBrokers();
    }

    @Test
    void shouldReturnEmptyWhenRetrievingAllBrokers() {
        when(brokerRepositoryMock.findAllBrokers()).thenReturn(Collections.emptyList());

        var result = brokerService.findAll();

        assertTrue(result.isEmpty());
        verify(brokerRepositoryMock).findAllBrokers();
    }
}
