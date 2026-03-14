package com.distasilucas.exception;

import com.distasilucas.model.response.ErrorResponse;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApiExceptionHandlerTest {

    @Mock
    private UriInfo uriInfo;

    @InjectMocks
    private ApiExceptionHandler apiExceptionHandler;

    @Test
    void shouldHandleApiException() {
        var message = "Invalid request parameter";
        var exception = new ApiException(message, Response.Status.BAD_REQUEST);

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create("http://localhost:8080/api/users"));

        try (var response = apiExceptionHandler.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals("Bad Request", errorResponse.title());
            assertEquals(400, errorResponse.status());
            assertNull(errorResponse.detail());
            assertEquals(java.util.List.of("Invalid request parameter"), errorResponse.errors());
            assertEquals("http://localhost:8080/api/users", errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    @Test
    void shouldHandleApiExceptionWithNullUriInfo() throws Exception {
        var uriInfoField = ApiExceptionHandler.class.getDeclaredField("uriInfo");
        uriInfoField.setAccessible(true);
        uriInfoField.set(apiExceptionHandler, null);
        var message = "Test error";
        var exception = new ApiException(message, Response.Status.BAD_REQUEST);

        try (var response = apiExceptionHandler.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals("Bad Request", errorResponse.title());
            assertEquals(400, errorResponse.status());
            assertNull(errorResponse.detail());
            assertEquals(java.util.List.of("Test error"), errorResponse.errors());
            assertEquals("unknown", errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    @Test
    void shouldHandleApiExceptionWithNullMessage() {
        var exception = new ApiException(null, Response.Status.BAD_REQUEST);

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create("http://localhost:8080/api/test"));

        try (var response = apiExceptionHandler.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals("Bad Request", errorResponse.title());
            assertEquals(400, errorResponse.status());
            assertNull(errorResponse.detail());
            assertEquals(java.util.List.of("Unknown error"), errorResponse.errors());
            assertEquals("http://localhost:8080/api/test", errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    @Test
    void shouldHandleApiExceptionWithEmptyMessage() {
        var exception = new ApiException("", Response.Status.BAD_REQUEST);

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create("http://localhost:8080/api/test"));

        try (var response = apiExceptionHandler.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals("Bad Request", errorResponse.title());
            assertEquals(400, errorResponse.status());
            assertNull(errorResponse.detail());
            assertEquals(java.util.List.of("Unknown error"), errorResponse.errors());
            assertEquals("http://localhost:8080/api/test", errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }
}
