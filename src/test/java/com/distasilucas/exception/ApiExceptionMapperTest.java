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
import java.util.List;

import static com.distasilucas.constants.Constants.DEFAULT_PROBLEM_TYPE;
import static com.distasilucas.constants.Constants.PROBLEM_DETAILS_MEDIA_TYPE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApiExceptionMapperTest {

    @Mock
    private UriInfo uriInfo;

    @InjectMocks
    private ApiExceptionMapper apiExceptionMapper;

    private static final String URL_INSTANCE = "http://localhost:8080/test";

    @Test
    void shouldHandleApiException() {
        var message = "Invalid request parameter";
        var exception = new ApiException(message, Response.Status.BAD_REQUEST);

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create("http://localhost:8080/users"));

        try (var response = apiExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, response.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals("Bad Request", errorResponse.title());
            assertEquals(400, errorResponse.status());
            assertNull(errorResponse.detail());
            assertEquals(List.of("Invalid request parameter"), errorResponse.errors());
            assertEquals("http://localhost:8080/users", errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    @Test
    void shouldHandleApiExceptionWithNullUriInfo() throws Exception {
        var uriInfoField = ApiExceptionMapper.class.getDeclaredField("uriInfo");
        uriInfoField.setAccessible(true);
        uriInfoField.set(apiExceptionMapper, null);
        var message = "Test error";
        var exception = new ApiException(message, Response.Status.BAD_REQUEST);

        try (var response = apiExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, response.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals("Bad Request", errorResponse.title());
            assertEquals(400, errorResponse.status());
            assertNull(errorResponse.detail());
            assertEquals(List.of("Test error"), errorResponse.errors());
            assertEquals("unknown", errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    @Test
    void shouldHandleApiExceptionWithNullMessage() {
        var exception = new ApiException(null, Response.Status.BAD_REQUEST);

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create(URL_INSTANCE));

        try (var response = apiExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, response.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals("Bad Request", errorResponse.title());
            assertEquals(400, errorResponse.status());
            assertNull(errorResponse.detail());
            assertEquals(List.of("Unknown error"), errorResponse.errors());
            assertEquals(URL_INSTANCE, errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    @Test
    void shouldHandleApiExceptionWithEmptyMessage() {
        var exception = new ApiException("", Response.Status.BAD_REQUEST);

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create(URL_INSTANCE));

        try (var response = apiExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, response.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals("Bad Request", errorResponse.title());
            assertEquals(400, errorResponse.status());
            assertNull(errorResponse.detail());
            assertEquals(List.of("Unknown error"), errorResponse.errors());
            assertEquals(URL_INSTANCE, errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    @Test
    void shouldHandleServerErrorApiExceptionWithInternalServerErrorStatus() {
        var exception = new ApiException("Unexpected server error", Response.Status.INTERNAL_SERVER_ERROR);

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create(URL_INSTANCE));

        try (var response = apiExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, response.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals("Internal Server Error", errorResponse.title());
            assertEquals(500, errorResponse.status());
            assertNull(errorResponse.detail());
            assertEquals(List.of("Unexpected server error"), errorResponse.errors());
            assertEquals(URL_INSTANCE, errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    @Test
    void shouldHandleServerErrorApiExceptionWithBadGatewayStatus() {
        var exception = new ApiException("Downstream unavailable", Response.Status.BAD_GATEWAY);

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create(URL_INSTANCE));

        try (var response = apiExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, response.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals("Bad Gateway", errorResponse.title());
            assertEquals(502, errorResponse.status());
            assertNull(errorResponse.detail());
            assertEquals(List.of("Downstream unavailable"), errorResponse.errors());
            assertEquals(URL_INSTANCE, errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    @Test
    void shouldHandleApiExceptionWithUnknownStatusCode() {
        var exception = new UnknownStatusApiException();

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create(URL_INSTANCE));

        try (var response = apiExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, response.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals("UNKNOWN", errorResponse.title());
            assertEquals(599, errorResponse.status());
            assertEquals(List.of("Unknown status"), errorResponse.errors());
            assertEquals(URL_INSTANCE, errorResponse.instance());
        }
    }

    private static class UnknownStatusApiException extends ApiException {

        private UnknownStatusApiException() {
            super("Unknown status", Response.Status.BAD_REQUEST);
        }

        @Override
        public int getStatusCode() {
            return 599;
        }
    }
}
