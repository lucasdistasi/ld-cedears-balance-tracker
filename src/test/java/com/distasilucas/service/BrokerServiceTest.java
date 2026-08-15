package com.distasilucas.service;

import com.distasilucas.entity.BrokerEntity;
import com.distasilucas.exception.ApiException;
import com.distasilucas.repository.BrokerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static com.distasilucas.service.TestUtils.BROKER_ID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BrokerServiceTest {

    @Mock
    private BrokerRepository brokerRepositoryMock;

    @Mock
    private CacheService cacheServiceMock;

    private BrokerService brokerService;

    @BeforeEach
    void setup() {
        brokerService = new BrokerService(cacheServiceMock, brokerRepositoryMock);
    }

    @Test
    void shouldReturnBrokerById() {
        var broker = TestUtils.brokerEntity();

        when(brokerRepositoryMock.findByIdOptional(BROKER_ID)).thenReturn(Optional.of(broker));

        var result = brokerService.findById(BROKER_ID);

        assertEquals(broker, result);
        verify(brokerRepositoryMock).findByIdOptional(BROKER_ID);
    }

    @Test
    void shouldThrowApiExceptionWhenBrokerNotFound() {
        when(brokerRepositoryMock.findByIdOptional(BROKER_ID)).thenReturn(Optional.empty());

        var exception = assertThrows(ApiException.class, () -> brokerService.findById(BROKER_ID));

        assertEquals(404, exception.getStatusCode());
        assertEquals("Broker with id 'b1767d88-1f8f-4245-87fc-ac10cb2ffb6c' not found", exception.getMessage());
        verify(brokerRepositoryMock).findByIdOptional(BROKER_ID);
    }

    @Test
    void shouldSaveBrokerSuccessfully() {
        var brokerRequest = TestUtils.brokerRequest();
        var captor = ArgumentCaptor.forClass(BrokerEntity.class);

        doNothing().when(brokerRepositoryMock).validateNameDoesNotExists(brokerRequest.name());
        doNothing().when(brokerRepositoryMock).persist(captor.capture());

        var result = brokerService.save(brokerRequest);

        assertEquals(captor.getValue(), result);
        verify(brokerRepositoryMock).validateNameDoesNotExists(brokerRequest.name());
        verify(brokerRepositoryMock).persist(captor.getValue());
        verify(cacheServiceMock).invalidateAllBrokersCache();
    }

    @Test
    void shouldUpdateBrokerSuccessfully() {
        var brokerRequest = TestUtils.brokerRequest();
        var updatedEntity = TestUtils.brokerEntity();

        when(brokerRepositoryMock.hasAssociatedCedears(BROKER_ID)).thenReturn(false);
        doNothing().when(brokerRepositoryMock).validateNameDoesNotExists(brokerRequest.name());
        when(brokerRepositoryMock.update(BROKER_ID, brokerRequest)).thenReturn(updatedEntity);

        var result = brokerService.update(BROKER_ID, brokerRequest);

        assertEquals(updatedEntity, result);
        verify(brokerRepositoryMock).hasAssociatedCedears(BROKER_ID);
        verify(brokerRepositoryMock).validateNameDoesNotExists(brokerRequest.name());
        verify(brokerRepositoryMock).update(BROKER_ID, brokerRequest);
        verify(cacheServiceMock).invalidateBrokerCaches(BROKER_ID);
    }

    @Test
    void shouldRetrieveAllBrokers() {
        var brokerEntity = TestUtils.brokerEntity();

        when(brokerRepositoryMock.listAll()).thenReturn(List.of(brokerEntity));

        var result = brokerService.findAll();

        assertEquals(1, result.size());
        assertEquals(List.of(brokerEntity), result);
        verify(brokerRepositoryMock).listAll();
    }

    @Test
    void shouldReturnEmptyWhenRetrievingAllBrokers() {
        when(brokerRepositoryMock.listAll()).thenReturn(Collections.emptyList());

        var result = brokerService.findAll();

        assertTrue(result.isEmpty());
        verify(brokerRepositoryMock).listAll();
    }

    @Test
    void shouldDeleteBroker() {
        when(brokerRepositoryMock.hasAssociatedCedears(BROKER_ID)).thenReturn(false);
        when(brokerRepositoryMock.deleteById(BROKER_ID)).thenReturn(true);

        brokerService.deleteById(BROKER_ID);

        verify(brokerRepositoryMock).hasAssociatedCedears(BROKER_ID);
        verify(brokerRepositoryMock).deleteById(BROKER_ID);
        verify(cacheServiceMock).invalidateBrokerCaches(BROKER_ID);
    }

    @Test
    void shouldNotDeleteBrokerWhenNotFound() {
        when(brokerRepositoryMock.hasAssociatedCedears(BROKER_ID)).thenReturn(false);
        when(brokerRepositoryMock.deleteById(BROKER_ID)).thenReturn(false);

        brokerService.deleteById(BROKER_ID);

        verify(brokerRepositoryMock).hasAssociatedCedears(BROKER_ID);
        verify(brokerRepositoryMock).deleteById(BROKER_ID);
        verify(cacheServiceMock, never()).invalidateBrokerCaches(BROKER_ID);
    }

    @Test
    void shouldThrowApiExceptionWhenBrokerHasAssociatedCedears() {
        when(brokerRepositoryMock.hasAssociatedCedears(BROKER_ID)).thenReturn(true);

        var exception = assertThrows(ApiException.class, () -> brokerService.deleteById(BROKER_ID));

        assertEquals(409, exception.getStatusCode());
        assertEquals("Cannot delete broker", exception.getMessage());
        assertEquals("Broker has associated cedears", exception.getDetail());
        verify(brokerRepositoryMock).hasAssociatedCedears(BROKER_ID);
        verify(brokerRepositoryMock, never()).deleteById(BROKER_ID);
        verify(cacheServiceMock, never()).invalidateBrokerCaches(BROKER_ID);
    }

    @Test
    void shouldThrowApiExceptionWhenUpdatingBrokerWithAssociatedCedears() {
        var brokerRequest = TestUtils.brokerRequest();

        when(brokerRepositoryMock.hasAssociatedCedears(BROKER_ID)).thenReturn(true);

        var exception = assertThrows(ApiException.class, () -> brokerService.update(BROKER_ID, brokerRequest));

        assertEquals(409, exception.getStatusCode());
        assertEquals("Cannot update broker", exception.getMessage());
        assertEquals("Broker has associated cedears", exception.getDetail());
        verify(brokerRepositoryMock).hasAssociatedCedears(BROKER_ID);
        verify(brokerRepositoryMock, never()).validateNameDoesNotExists(any());
        verify(brokerRepositoryMock, never()).update(BROKER_ID, brokerRequest);
        verify(cacheServiceMock, never()).invalidateBrokerCaches(BROKER_ID);
    }
}
