package com.distasilucas.service;

import com.distasilucas.entity.BrokerEntity;
import com.distasilucas.exception.ApiException;
import com.distasilucas.model.event.CacheInvalidationTrigger;
import com.distasilucas.model.event.CacheInvalidationTriggerEvent;
import com.distasilucas.model.request.BrokerRequest;
import com.distasilucas.repository.BrokerRepository;
import jakarta.enterprise.event.Event;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.distasilucas.service.TestUtils.BROKER_ID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BrokerServiceTest {

    @Mock
    private BrokerRepository brokerRepositoryMock;

    @Mock
    private Event<CacheInvalidationTriggerEvent> cacheInvalidationEventMock;

    private BrokerService brokerService;

    @BeforeEach
    void setup() {
        brokerService = new BrokerService(brokerRepositoryMock, cacheInvalidationEventMock);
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
        var brokerEntityCaptor = ArgumentCaptor.forClass(BrokerEntity.class);
        var cacheEventCaptor = ArgumentCaptor.forClass(CacheInvalidationTriggerEvent.class);

        doNothing().when(brokerRepositoryMock).validateNameDoesNotExists(brokerRequest.name());
        doNothing().when(brokerRepositoryMock).persist(brokerEntityCaptor.capture());

        var result = brokerService.save(brokerRequest);

        assertEquals(brokerEntityCaptor.getValue(), result);
        verify(brokerRepositoryMock).validateNameDoesNotExists(brokerRequest.name());
        verify(brokerRepositoryMock).persist(brokerEntityCaptor.getValue());
        verify(cacheInvalidationEventMock).fire(cacheEventCaptor.capture());

        var event = cacheEventCaptor.getValue();
        assertEquals(CacheInvalidationTrigger.BROKER_SAVED, event.trigger());
        assertNull(event.brokerId());
        assertNull(null, event.ticker());
    }

    @Test
    void shouldUpdateBrokerSuccessfully() {
        var brokerRequest = new BrokerRequest("IOL");
        var existingEntity = TestUtils.brokerEntity();
        var updatedEntity = new BrokerEntity(BROKER_ID, "IOL");

        when(brokerRepositoryMock.hasAssociatedCedears(BROKER_ID)).thenReturn(false);
        when(brokerRepositoryMock.findByIdOptional(BROKER_ID)).thenReturn(Optional.of(existingEntity));
        doNothing().when(brokerRepositoryMock).validateNameDoesNotExists(brokerRequest.name(), BROKER_ID);
        when(brokerRepositoryMock.update(BROKER_ID, brokerRequest)).thenReturn(updatedEntity);

        var result = brokerService.update(BROKER_ID, brokerRequest);

        assertEquals(updatedEntity, result);
        InOrder repositoryCalls = inOrder(brokerRepositoryMock);
        repositoryCalls.verify(brokerRepositoryMock).findByIdOptional(BROKER_ID);
        repositoryCalls.verify(brokerRepositoryMock).hasAssociatedCedears(BROKER_ID);
        repositoryCalls.verify(brokerRepositoryMock).validateNameDoesNotExists(brokerRequest.name(), BROKER_ID);
        repositoryCalls.verify(brokerRepositoryMock).update(BROKER_ID, brokerRequest);
        verifyBrokerMutatedEvent(BROKER_ID, CacheInvalidationTrigger.BROKER_MUTATED);
    }

    @Test
    void shouldSkipPersistenceAndCacheInvalidationWhenBrokerNameIsUnchanged() {
        var brokerRequest = new BrokerRequest("BALANZ");
        var existingBroker = TestUtils.brokerEntity();

        when(brokerRepositoryMock.findByIdOptional(BROKER_ID)).thenReturn(Optional.of(existingBroker));

        var result = brokerService.update(BROKER_ID, brokerRequest);

        assertEquals(existingBroker, result);
        verify(brokerRepositoryMock).findByIdOptional(BROKER_ID);
        verify(brokerRepositoryMock, never()).hasAssociatedCedears(BROKER_ID);
        verify(brokerRepositoryMock, never()).validateNameDoesNotExists(any(String.class), any(UUID.class));
        verify(brokerRepositoryMock, never()).update(BROKER_ID, brokerRequest);
        verify(cacheInvalidationEventMock, never()).fire(any());
    }

    @Test
    void shouldThrowNotFoundBeforeCheckingAssociationsWhenUpdatingMissingBroker() {
        var brokerRequest = new BrokerRequest("BALANZ");
        when(brokerRepositoryMock.findByIdOptional(BROKER_ID)).thenReturn(Optional.empty());

        var exception = assertThrows(ApiException.class, () -> brokerService.update(BROKER_ID, brokerRequest));

        assertEquals(404, exception.getStatusCode());
        assertEquals("Broker with id 'b1767d88-1f8f-4245-87fc-ac10cb2ffb6c' not found", exception.getMessage());
        verify(brokerRepositoryMock).findByIdOptional(BROKER_ID);
        verify(brokerRepositoryMock, never()).hasAssociatedCedears(BROKER_ID);
        verify(brokerRepositoryMock, never()).validateNameDoesNotExists(any(String.class), any(UUID.class));
        verify(brokerRepositoryMock, never()).update(BROKER_ID, brokerRequest);
        verify(cacheInvalidationEventMock, never()).fire(any());
    }

    @Test
    void shouldNotUpdateOrInvalidateCachesWhenRequestedNameAlreadyExists() {
        var brokerRequest = new BrokerRequest("IOL");
        when(brokerRepositoryMock.findByIdOptional(BROKER_ID)).thenReturn(Optional.of(TestUtils.brokerEntity()));
        when(brokerRepositoryMock.hasAssociatedCedears(BROKER_ID)).thenReturn(false);
        doThrow(new ApiException("Broker with name IOL already exists", Response.Status.CONFLICT))
                .when(brokerRepositoryMock)
                .validateNameDoesNotExists(brokerRequest.name(), BROKER_ID);

        var exception = assertThrows(ApiException.class, () -> brokerService.update(BROKER_ID, brokerRequest));

        assertEquals(409, exception.getStatusCode());
        assertEquals("Broker with name IOL already exists", exception.getMessage());
        InOrder repositoryCalls = inOrder(brokerRepositoryMock);
        repositoryCalls.verify(brokerRepositoryMock).findByIdOptional(BROKER_ID);
        repositoryCalls.verify(brokerRepositoryMock).hasAssociatedCedears(BROKER_ID);
        repositoryCalls.verify(brokerRepositoryMock).validateNameDoesNotExists(brokerRequest.name(), BROKER_ID);
        verify(brokerRepositoryMock, never()).update(BROKER_ID, brokerRequest);
        verify(cacheInvalidationEventMock, never()).fire(any());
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
        verifyBrokerMutatedEvent(BROKER_ID, CacheInvalidationTrigger.BROKER_MUTATED);
    }

    @Test
    void shouldNotDeleteBrokerWhenNotFound() {
        when(brokerRepositoryMock.hasAssociatedCedears(BROKER_ID)).thenReturn(false);
        when(brokerRepositoryMock.deleteById(BROKER_ID)).thenReturn(false);

        brokerService.deleteById(BROKER_ID);

        verify(brokerRepositoryMock).hasAssociatedCedears(BROKER_ID);
        verify(brokerRepositoryMock).deleteById(BROKER_ID);
        verify(cacheInvalidationEventMock, never()).fire(any());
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
        verify(cacheInvalidationEventMock, never()).fire(any());
    }

    @Test
    void shouldThrowApiExceptionWhenUpdatingBrokerWithAssociatedCedears() {
        var brokerRequest = new BrokerRequest("IOL");
        when(brokerRepositoryMock.findByIdOptional(BROKER_ID)).thenReturn(Optional.of(TestUtils.brokerEntity()));

        when(brokerRepositoryMock.hasAssociatedCedears(BROKER_ID)).thenReturn(true);

        var exception = assertThrows(ApiException.class, () -> brokerService.update(BROKER_ID, brokerRequest));

        assertEquals(409, exception.getStatusCode());
        assertEquals("Cannot update broker", exception.getMessage());
        assertEquals("Broker has associated cedears", exception.getDetail());
        InOrder repositoryCalls = inOrder(brokerRepositoryMock);
        repositoryCalls.verify(brokerRepositoryMock).findByIdOptional(BROKER_ID);
        repositoryCalls.verify(brokerRepositoryMock).hasAssociatedCedears(BROKER_ID);
        verify(brokerRepositoryMock).hasAssociatedCedears(BROKER_ID);
        verify(brokerRepositoryMock, never()).validateNameDoesNotExists(any(String.class), any(UUID.class));
        verify(brokerRepositoryMock, never()).update(BROKER_ID, brokerRequest);
        verify(cacheInvalidationEventMock, never()).fire(any());
    }

    private void verifyBrokerMutatedEvent(UUID expectedBrokerId, CacheInvalidationTrigger expectedTrigger) {
        var captor = ArgumentCaptor.forClass(CacheInvalidationTriggerEvent.class);
        verify(cacheInvalidationEventMock).fire(captor.capture());

        var event = captor.getValue();
        assertEquals(expectedTrigger, event.trigger());
        assertEquals(expectedBrokerId, event.brokerId());
        assertNull(null, event.ticker());
    }
}
