package com.distasilucas.exception;

import com.distasilucas.model.response.ErrorResponse;
import jakarta.persistence.OptimisticLockException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.net.URI;
import java.util.List;

import static com.distasilucas.constants.Constants.DEFAULT_PROBLEM_TYPE;
import static com.distasilucas.constants.Constants.PROBLEM_DETAILS_MEDIA_TYPE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OptimisticLockExceptionMapperTest {

    @Mock
    private UriInfo uriInfo;

    @InjectMocks
    private OptimisticLockExceptionMapper optimisticLockExceptionMapper;

    private static final String PATH = "http://localhost:8080/test";

    @Test
    void shouldReturnConflictWhenOptimisticLockExceptionIsThrown() {
        var exception = new OptimisticLockException("Row was updated by another transaction");

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create(PATH));

        try (var result = optimisticLockExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) result.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, result.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals("Conflict", errorResponse.title());
            assertEquals(409, errorResponse.status());
            assertEquals("The resource was modified by another transaction. Please retry.", errorResponse.detail());
            assertEquals(List.of("Concurrent modification detected"), errorResponse.errors());
            assertEquals(PATH, errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, result.getEntity());
        }
    }

    @Test
    void shouldReturnConflictWithUnknownPathWhenUriInfoIsNull() throws Exception {
        var uriInfoField = OptimisticLockExceptionMapper.class.getDeclaredField("uriInfo");
        uriInfoField.setAccessible(true);
        uriInfoField.set(optimisticLockExceptionMapper, null);

        var exception = new OptimisticLockException("Row was updated by another transaction");

        try (var result = optimisticLockExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) result.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, result.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals("Conflict", errorResponse.title());
            assertEquals(409, errorResponse.status());
            assertEquals("unknown", errorResponse.instance());
        }
    }

    @Test
    void shouldReturnResponseWithConflictStatus() {
        var exception = new OptimisticLockException("Stale object");

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create(PATH));

        try (var result = optimisticLockExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) result.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, result.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals(Response.Status.CONFLICT.getStatusCode(), result.getStatus());
        }
    }
}
