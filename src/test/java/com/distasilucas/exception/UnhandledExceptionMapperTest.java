package com.distasilucas.exception;

import com.distasilucas.model.response.ErrorResponse;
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
class UnhandledExceptionMapperTest {

    @Mock
    private UriInfo uriInfo;

    @InjectMocks
    private UnhandledExceptionMapper unhandledExceptionMapper;

    private static final String PATH = "http://localhost:8080/test";
    private static final String UNKNOWN_ERROR = "Unknown error";
    private static final String UNEXPECTED_ERROR = "Unexpected error";

    @Test
    void shouldHandleUnhandledRuntimeException() {
        var exception = new RuntimeException("Unexpected runtime error");

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create(PATH));

        try (var response = unhandledExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, response.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals(UNEXPECTED_ERROR, errorResponse.title());
            assertEquals(500, errorResponse.status());
            assertEquals(UNEXPECTED_ERROR, errorResponse.detail());
            assertEquals(List.of(UNKNOWN_ERROR), errorResponse.errors());
            assertEquals(PATH, errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    @Test
    void shouldHandleUnhandledNullPointerException() {
        var exception = new NullPointerException("Null reference");

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create(PATH));

        try (var response = unhandledExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, response.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals(UNEXPECTED_ERROR, errorResponse.title());
            assertEquals(500, errorResponse.status());
            assertEquals(UNEXPECTED_ERROR, errorResponse.detail());
            assertEquals(List.of(UNKNOWN_ERROR), errorResponse.errors());
            assertEquals(PATH, errorResponse.instance());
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

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, response.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals(UNEXPECTED_ERROR, errorResponse.title());
            assertEquals(500, response.getStatus());
            assertEquals(UNEXPECTED_ERROR, errorResponse.detail());
            assertEquals(List.of(UNKNOWN_ERROR), errorResponse.errors());
            assertEquals("unknown", errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    @Test
    void shouldHandleUnhandledRuntimeExceptionWithDefaultMessage() {
        var exception = new RuntimeException((String) null);

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create(PATH));

        try (var response = unhandledExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, response.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals(UNEXPECTED_ERROR, errorResponse.title());
            assertEquals(500, response.getStatus());
            assertEquals(UNEXPECTED_ERROR, errorResponse.detail());
            assertEquals(List.of(UNKNOWN_ERROR), errorResponse.errors());
            assertEquals(PATH, errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }
}
