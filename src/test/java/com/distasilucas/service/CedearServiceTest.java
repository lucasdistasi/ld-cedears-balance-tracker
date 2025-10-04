package com.distasilucas.service;

import com.distasilucas.exception.ApiException;
import com.distasilucas.repository.CedearRepository;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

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

        when(cedearRepositoryMock.findOptionalById(CEDEAR_ID)).thenReturn(Optional.of(entity));

        var result = cedearService.findById(CEDEAR_ID);

        assertEquals(entity, result);
        verify(cedearRepositoryMock).findOptionalById(CEDEAR_ID);
    }

    @Test
    void shouldThrowApiExceptionWhenCedearNotFound() {
        when(cedearRepositoryMock.findOptionalById(CEDEAR_ID)).thenReturn(Optional.empty());

        var exception = assertThrows(ApiException.class, () -> cedearService.findById(CEDEAR_ID));

        assertEquals(Response.Status.NOT_FOUND.getStatusCode(), exception.getStatusCode());
        assertEquals("Cedear with id [1733baaf-f676-48b1-b7a0-5f6597e1ba7e] not found", exception.getMessage());
        verify(cedearRepositoryMock).findOptionalById(CEDEAR_ID);
    }

    @Test
    void shouldRetrieveAllCedears() {
        var entity = TestUtils.cedearEntity();

        when(cedearRepositoryMock.findAllList()).thenReturn(List.of(entity));

        var result = cedearService.findAll();

        assertEquals(1, result.size());
        assertEquals(List.of(entity), result);
        verify(cedearRepositoryMock).findAllList();
    }

    @Test
    void shouldReturnEmptyWhenRetrievingAllCedears() {
        when(cedearRepositoryMock.findAllList()).thenReturn(Collections.emptyList());

        var result = cedearService.findAll();

        assertTrue(result.isEmpty());
        verify(cedearRepositoryMock).findAllList();
    }
}
