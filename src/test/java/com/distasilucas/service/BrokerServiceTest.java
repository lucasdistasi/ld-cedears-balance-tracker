package com.distasilucas.service;

import com.distasilucas.entity.BrokerEntity;
import com.distasilucas.exception.ApiException;
import com.distasilucas.model.Broker;
import com.distasilucas.model.BrokerManagement;
import com.distasilucas.model.event.CacheInvalidationTrigger;
import com.distasilucas.model.event.CacheInvalidationTriggerEvent;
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
import java.util.Set;
import java.util.UUID;

import static com.distasilucas.service.TestUtils.BROKER_ID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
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
    void shouldReturnBrokerByIdWithoutExposingPersistenceEntity() {
        when(brokerRepositoryMock.findByIdOptional(BROKER_ID)).thenReturn(Optional.of(TestUtils.brokerEntity()));

        var result = brokerService.findById(BROKER_ID);

        assertEquals(TestUtils.broker(), result);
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
    void shouldReturnManagementStateWhenFindingBrokerById() {
        when(brokerRepositoryMock.findByIdOptional(BROKER_ID)).thenReturn(Optional.of(TestUtils.brokerEntity()));
        when(brokerRepositoryMock.hasAssociatedCedearsForRead(BROKER_ID)).thenReturn(true);

        var result = brokerService.findByIdForManagement(BROKER_ID);

        assertEquals(new BrokerManagement(TestUtils.broker(), false, false), result);
        verify(brokerRepositoryMock).findByIdOptional(BROKER_ID);
        verify(brokerRepositoryMock).hasAssociatedCedearsForRead(BROKER_ID);
    }

    @Test
    void shouldSaveBrokerAndReturnManagementState() {
        var brokerName = "Balanz";
        var eventCaptor = ArgumentCaptor.forClass(CacheInvalidationTriggerEvent.class);

        when(brokerRepositoryMock.persistBroker(brokerName)).thenReturn(TestUtils.brokerEntity());

        var result = brokerService.save(brokerName);

        assertEquals(new BrokerManagement(TestUtils.broker(), true, true), result);
        verify(brokerRepositoryMock).validateNameDoesNotExists(brokerName);
        verify(brokerRepositoryMock).persistBroker(brokerName);
        verify(cacheInvalidationEventMock).fire(eventCaptor.capture());

        var event = eventCaptor.getValue();
        assertEquals(CacheInvalidationTrigger.BROKER_SAVED, event.trigger());
        assertNull(event.brokerId());
        assertNull(event.ticker());
    }

    @Test
    void shouldUpdateBrokerAndReturnManagementState() {
        var brokerName = "IOL";
        var existingEntity = TestUtils.brokerEntity();
        var updatedEntity = new BrokerEntity(BROKER_ID, brokerName);

        when(brokerRepositoryMock.findByIdOptional(BROKER_ID)).thenReturn(Optional.of(existingEntity));
        when(brokerRepositoryMock.hasAssociatedCedears(BROKER_ID)).thenReturn(false);
        when(brokerRepositoryMock.update(existingEntity, brokerName)).thenReturn(updatedEntity);

        var result = brokerService.update(BROKER_ID, brokerName);

        assertEquals(new BrokerManagement(new Broker(BROKER_ID, brokerName), true, true), result);
        InOrder repositoryCalls = inOrder(brokerRepositoryMock);
        repositoryCalls.verify(brokerRepositoryMock).findByIdOptional(BROKER_ID);
        repositoryCalls.verify(brokerRepositoryMock).hasAssociatedCedears(BROKER_ID);
        repositoryCalls.verify(brokerRepositoryMock).validateNameDoesNotExists(brokerName, BROKER_ID);
        repositoryCalls.verify(brokerRepositoryMock).update(existingEntity, brokerName);
        verifyBrokerMutatedEvent(BROKER_ID, CacheInvalidationTrigger.BROKER_MUTATED);
    }

    @Test
    void shouldReturnCurrentManagementStateWhenBrokerNameIsUnchanged() {
        when(brokerRepositoryMock.findByIdOptional(BROKER_ID)).thenReturn(Optional.of(TestUtils.brokerEntity()));
        when(brokerRepositoryMock.hasAssociatedCedearsForRead(BROKER_ID)).thenReturn(true);

        var result = brokerService.update(BROKER_ID, "BALANZ");

        assertEquals(new BrokerManagement(TestUtils.broker(), false, false), result);
        verify(brokerRepositoryMock).findByIdOptional(BROKER_ID);
        verify(brokerRepositoryMock).hasAssociatedCedearsForRead(BROKER_ID);
        verify(brokerRepositoryMock, never()).hasAssociatedCedears(BROKER_ID);
        verify(brokerRepositoryMock, never()).update(any(BrokerEntity.class), anyString());
        verify(cacheInvalidationEventMock, never()).fire(any());
    }

    @Test
    void shouldThrowNotFoundBeforeCheckingAssociationsWhenUpdatingMissingBroker() {
        when(brokerRepositoryMock.findByIdOptional(BROKER_ID)).thenReturn(Optional.empty());

        var exception = assertThrows(ApiException.class, () -> brokerService.update(BROKER_ID, "BALANZ"));

        assertEquals(404, exception.getStatusCode());
        assertEquals("Broker with id 'b1767d88-1f8f-4245-87fc-ac10cb2ffb6c' not found", exception.getMessage());
        verify(brokerRepositoryMock).findByIdOptional(BROKER_ID);
        verify(brokerRepositoryMock, never()).hasAssociatedCedears(BROKER_ID);
        verify(brokerRepositoryMock, never()).update(any(BrokerEntity.class), anyString());
        verify(cacheInvalidationEventMock, never()).fire(any());
    }

    @Test
    void shouldNotUpdateOrInvalidateCachesWhenRequestedNameAlreadyExists() {
        var brokerName = "IOL";

        when(brokerRepositoryMock.findByIdOptional(BROKER_ID)).thenReturn(Optional.of(TestUtils.brokerEntity()));
        when(brokerRepositoryMock.hasAssociatedCedears(BROKER_ID)).thenReturn(false);
        doThrow(new ApiException("Broker with name IOL already exists", Response.Status.CONFLICT))
                .when(brokerRepositoryMock)
                .validateNameDoesNotExists(brokerName, BROKER_ID);

        var exception = assertThrows(ApiException.class, () -> brokerService.update(BROKER_ID, brokerName));

        assertEquals(409, exception.getStatusCode());
        assertEquals("Broker with name IOL already exists", exception.getMessage());
        InOrder repositoryCalls = inOrder(brokerRepositoryMock);
        repositoryCalls.verify(brokerRepositoryMock).findByIdOptional(BROKER_ID);
        repositoryCalls.verify(brokerRepositoryMock).hasAssociatedCedears(BROKER_ID);
        repositoryCalls.verify(brokerRepositoryMock).validateNameDoesNotExists(brokerName, BROKER_ID);
        verify(brokerRepositoryMock, never()).update(any(BrokerEntity.class), anyString());
        verify(cacheInvalidationEventMock, never()).fire(any());
    }

    @Test
    void shouldReturnAllBrokersWithManagementStateUsingOneBatchLookup() {
        when(brokerRepositoryMock.listAll()).thenReturn(List.of(TestUtils.brokerEntity()));
        when(brokerRepositoryMock.findBrokerIdsWithAssociatedCedears(List.of(BROKER_ID))).thenReturn(Set.of(BROKER_ID));

        var result = brokerService.findAllForManagement();

        assertEquals(List.of(new BrokerManagement(TestUtils.broker(), false, false)), result);
        verify(brokerRepositoryMock).listAll();
        verify(brokerRepositoryMock).findBrokerIdsWithAssociatedCedears(List.of(BROKER_ID));
    }

    @Test
    void shouldReturnEmptyListWithoutCheckingAssociatedCedearsWhenNoBrokersExist() {
        when(brokerRepositoryMock.listAll()).thenReturn(Collections.emptyList());

        var result = brokerService.findAllForManagement();

        assertTrue(result.isEmpty());
        verify(brokerRepositoryMock).listAll();
        verify(brokerRepositoryMock, never()).findBrokerIdsWithAssociatedCedears(any());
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
    void shouldNotInvalidateCachesWhenBrokerWasNotFoundDuringDelete() {
        when(brokerRepositoryMock.hasAssociatedCedears(BROKER_ID)).thenReturn(false);
        when(brokerRepositoryMock.deleteById(BROKER_ID)).thenReturn(false);

        brokerService.deleteById(BROKER_ID);

        verify(brokerRepositoryMock).hasAssociatedCedears(BROKER_ID);
        verify(brokerRepositoryMock).deleteById(BROKER_ID);
        verify(cacheInvalidationEventMock, never()).fire(any());
    }

    @Test
    void shouldThrowApiExceptionWhenBrokerHasAssociatedCedearsDuringDelete() {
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
        when(brokerRepositoryMock.findByIdOptional(BROKER_ID)).thenReturn(Optional.of(TestUtils.brokerEntity()));
        when(brokerRepositoryMock.hasAssociatedCedears(BROKER_ID)).thenReturn(true);

        var exception = assertThrows(ApiException.class, () -> brokerService.update(BROKER_ID, "IOL"));

        assertEquals(409, exception.getStatusCode());
        assertEquals("Cannot update broker", exception.getMessage());
        assertEquals("Broker has associated cedears", exception.getDetail());
        InOrder repositoryCalls = inOrder(brokerRepositoryMock);
        repositoryCalls.verify(brokerRepositoryMock).findByIdOptional(BROKER_ID);
        repositoryCalls.verify(brokerRepositoryMock).hasAssociatedCedears(BROKER_ID);
        verify(brokerRepositoryMock, never()).validateNameDoesNotExists("IOL", BROKER_ID);
        verify(brokerRepositoryMock, never()).update(any(BrokerEntity.class), anyString());
        verify(cacheInvalidationEventMock, never()).fire(any());
    }

    private void verifyBrokerMutatedEvent(UUID expectedBrokerId, CacheInvalidationTrigger expectedTrigger) {
        var captor = ArgumentCaptor.forClass(CacheInvalidationTriggerEvent.class);
        verify(cacheInvalidationEventMock).fire(captor.capture());

        var event = captor.getValue();
        assertEquals(expectedTrigger, event.trigger());
        assertEquals(expectedBrokerId, event.brokerId());
        assertNull(event.ticker());
    }
}
