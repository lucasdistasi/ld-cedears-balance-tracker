package com.distasilucas.exception;

import com.distasilucas.model.response.ErrorResponse;
import jakarta.ws.rs.ProcessingException;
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
class ProcessingExceptionMapperTest {

    @Mock
    private UriInfo uriInfo;

    @InjectMocks
    private ProcessingExceptionMapper processingExceptionMapper;

    private static final String PATH = "http://localhost:8080/test";

    @Test
    void shouldHandleProcessingException() {
        var exception = new ProcessingException("Connection refused");

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create(PATH));

        try (var response = processingExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, response.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals("Bad Gateway", errorResponse.title());
            assertEquals(502, errorResponse.status());
            assertEquals("Could not communicate with downstream service", errorResponse.detail());
            assertEquals(List.of("Downstream service unavailable"), errorResponse.errors());
            assertEquals(PATH, errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    @Test
    void shouldHandleProcessingExceptionWithNullUriInfo() throws Exception {
        var uriInfoField = ProcessingExceptionMapper.class.getDeclaredField("uriInfo");
        uriInfoField.setAccessible(true);
        uriInfoField.set(processingExceptionMapper, null);
        var exception = new ProcessingException("Connection refused");

        try (var response = processingExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, response.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals("Bad Gateway", errorResponse.title());
            assertEquals(502, response.getStatus());
            assertEquals("Could not communicate with downstream service", errorResponse.detail());
            assertEquals(List.of("Downstream service unavailable"), errorResponse.errors());
            assertEquals("unknown", errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }
}
