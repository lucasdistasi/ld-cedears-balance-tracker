package com.distasilucas.exception;

import com.distasilucas.model.response.ErrorResponse;
import com.fasterxml.jackson.core.JsonParseException;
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
class JsonParseExceptionMapperTest {

    @Mock
    private UriInfo uriInfo;

    @InjectMocks
    private JsonParseExceptionMapper jsonParseExceptionMapper;

    @Test
    void shouldReturnBadRequestWithProperErrorResponse() {
        var exception = new JsonParseException(null, "Unexpected character ('}' (code 125)): was expecting a colon to separate field name and value");

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create("http://localhost:8080/test"));

        try (var response = jsonParseExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, response.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals("Malformed JSON request", errorResponse.title());
            assertEquals(400, errorResponse.status());
            assertEquals("The request body could not be parsed as valid JSON", errorResponse.detail());
            assertEquals(List.of("Could not parse request body"), errorResponse.errors());
            assertEquals("http://localhost:8080/test", errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    @Test
    void shouldReturnBadRequestWithUnknownPathWhenUriInfoIsNull() throws Exception {
        var uriInfoField = JsonParseExceptionMapper.class.getDeclaredField("uriInfo");
        uriInfoField.setAccessible(true);
        uriInfoField.set(jsonParseExceptionMapper, null);
        var exception = new JsonParseException(null, "Malformed JSON");

        try (var response = jsonParseExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, response.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals("Malformed JSON request", errorResponse.title());
            assertEquals(400, errorResponse.status());
            assertEquals("The request body could not be parsed as valid JSON", errorResponse.detail());
            assertEquals(List.of("Could not parse request body"), errorResponse.errors());
            assertEquals("unknown", errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }
}
