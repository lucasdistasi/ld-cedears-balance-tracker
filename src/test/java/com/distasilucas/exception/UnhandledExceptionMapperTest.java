package com.distasilucas.exception;

import com.distasilucas.model.response.ErrorResponse;
import jakarta.ws.rs.core.UriInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UnhandledExceptionMapperTest {

    @Mock
    private UriInfo uriInfo;

    @InjectMocks
    private UnhandledExceptionMapper unhandledExceptionMapper;

    @Test
    void shouldHandleUnhandledRuntimeException() {
        var exception = new RuntimeException("Unexpected runtime error");

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create("http://localhost:8080/api/test"));

        try (var response = unhandledExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(500, errorResponse.status());
            assertEquals("Unexpected error", errorResponse.message());
            assertEquals("http://localhost:8080/api/test", errorResponse.path());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    @Test
    void shouldHandleUnhandledNullPointerException() {
        var exception = new NullPointerException("Null reference");

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create("http://localhost:8080/api/test"));

        try (var response = unhandledExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(500, errorResponse.status());
            assertEquals("Unexpected error", errorResponse.message());
            assertEquals("http://localhost:8080/api/test", errorResponse.path());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    @Test
    void shouldHandleUnhandledRuntimeExceptionWithNullUriInfo() throws Exception {
        var uriInfoField = UnhandledExceptionMapper.class.getDeclaredField("uriInfo");
        uriInfoField.setAccessible(true);
        uriInfoField.set(unhandledExceptionMapper, null);
        var exception = new RuntimeException("Test error");

        try (var response = unhandledExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(500, response.getStatus());
            assertEquals("Unexpected error", errorResponse.message());
            assertEquals("unknown", errorResponse.path());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    @Test
    void shouldHandleUnhandledRuntimeExceptionWithDefaultMessage() {
        var exception = new RuntimeException((String) null);

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create("http://localhost:8080/api/test"));

        try (var response = unhandledExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(500, response.getStatus());
            assertEquals("Unexpected error", errorResponse.message());
            assertEquals("http://localhost:8080/api/test", errorResponse.path());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }
}