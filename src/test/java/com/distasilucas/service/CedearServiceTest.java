package com.distasilucas.service;

import com.distasilucas.repository.CedearRepository;
import jakarta.ws.rs.NotFoundException;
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
import static com.distasilucas.service.TestUtils.CEDEAR_ID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CedearServiceTest {

    @Mock
    private CedearRepository cedearRepositoryMock;
    private CedearService cedearService;

    @BeforeEach
    void setUp() {
        cedearService = new CedearService(cedearRepositoryMock);
    }

    @Test
    void shouldReturnCedearById() {
        var entity = TestUtils.cedearEntity();

        when(cedearRepositoryMock.findByIdOptional(CEDEAR_ID)).thenReturn(Optional.of(entity));

        var result = cedearService.findById(CEDEAR_ID);

        assertEquals(entity, result);
        verify(cedearRepositoryMock).findByIdOptional(CEDEAR_ID);
    }

    @Test
    void shouldThrowNotFoundExceptionWhenCedearNotFound() {
        when(cedearRepositoryMock.findByIdOptional(CEDEAR_ID)).thenReturn(Optional.empty());

        var exception = assertThrows(NotFoundException.class, () -> cedearService.findById(CEDEAR_ID));

        assertEquals(Response.Status.NOT_FOUND.getStatusCode(), exception.getResponse().getStatus());
        assertEquals("Cedear with id [1733baaf-f676-48b1-b7a0-5f6597e1ba7e] not found", exception.getMessage());
        verify(cedearRepositoryMock).findByIdOptional(CEDEAR_ID);
    }

    @Test
    void shouldReturnCedearByTickerAndBrokerId() {
        var entity = TestUtils.cedearEntity();

        when(cedearRepositoryMock.findByTickerAndBrokerId("SPY", BROKER_ID))
                .thenReturn(Optional.of(entity));

        var result = cedearService.findByTickerAndBrokerId("SPY", BROKER_ID);

        assertTrue(result.isPresent());
        assertEquals(entity, result.get());
        verify(cedearRepositoryMock).findByTickerAndBrokerId("SPY", BROKER_ID);
    }

    @Test
    void shouldReturnEmptyWhenCedearNotFoundByTickerAndBrokerId() {
        when(cedearRepositoryMock.findByTickerAndBrokerId("XYZ", BROKER_ID))
                .thenReturn(Optional.empty());

        var result = cedearService.findByTickerAndBrokerId("XYZ", BROKER_ID);

        assertTrue(result.isEmpty());
        verify(cedearRepositoryMock).findByTickerAndBrokerId("XYZ", BROKER_ID);
    }

    @Test
    void shouldRetrieveAllCedearsByBrokerId() {
        var entity = TestUtils.cedearEntity();

        when(cedearRepositoryMock.findAllByBrokerId(BROKER_ID)).thenReturn(List.of(entity));

        var result = cedearService.findAllByBrokerId(BROKER_ID);

        assertEquals(List.of(entity), result);
        verify(cedearRepositoryMock).findAllByBrokerId(BROKER_ID);
    }

    @Test
    void shouldReturnEmptyWhenNoCedearsFoundByBrokerId() {
        when(cedearRepositoryMock.findAllByBrokerId(BROKER_ID)).thenReturn(Collections.emptyList());

        var result = cedearService.findAllByBrokerId(BROKER_ID);

        assertTrue(result.isEmpty());
        verify(cedearRepositoryMock).findAllByBrokerId(BROKER_ID);
    }

    @Test
    void shouldRetrieveAllCedears() {
        var entity = TestUtils.cedearEntity();

        when(cedearRepositoryMock.listAll()).thenReturn(List.of(entity));

        var result = cedearService.findAll();

        assertEquals(1, result.size());
        assertEquals(List.of(entity), result);
        verify(cedearRepositoryMock).listAll();
    }

    @Test
    void shouldReturnEmptyWhenRetrievingAllCedears() {
        when(cedearRepositoryMock.listAll()).thenReturn(Collections.emptyList());

        var result = cedearService.findAll();

        assertTrue(result.isEmpty());
        verify(cedearRepositoryMock).listAll();
    }

    @Test
    void shouldDeleteCedearByIdWhenEntityExists() {
        when(cedearRepositoryMock.deleteById(CEDEAR_ID)).thenReturn(true);

        cedearService.deleteById(CEDEAR_ID);

        verify(cedearRepositoryMock).deleteById(CEDEAR_ID);
    }

    @Test
    void shouldNotDeleteCedearByIdWhenEntityDoesNotExist() {
        when(cedearRepositoryMock.deleteById(CEDEAR_ID)).thenReturn(false);

        cedearService.deleteById(CEDEAR_ID);

        verify(cedearRepositoryMock).deleteById(CEDEAR_ID);
    }
}
