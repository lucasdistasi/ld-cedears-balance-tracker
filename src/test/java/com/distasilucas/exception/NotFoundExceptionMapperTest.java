package com.distasilucas.exception;

import com.distasilucas.model.response.ErrorResponse;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.core.UriInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static com.distasilucas.constants.Constants.DEFAULT_PROBLEM_TYPE;
import static com.distasilucas.constants.Constants.PROBLEM_DETAILS_MEDIA_TYPE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotFoundExceptionMapperTest {

    @Mock
    private UriInfo uriInfo;

    @InjectMocks
    private NotFoundExceptionMapper mapper;

    @Test
    void shouldReturnNotFoundWithProperErrorResponse() {
        when(uriInfo.getAbsolutePath()).thenReturn(java.net.URI.create("http://localhost:8080/test"));
        var exception = new NotFoundException("No such resource");

        try (var response = mapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, response.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals("Resource not found", errorResponse.title());
            assertEquals(404, errorResponse.status());
            assertEquals("The requested resource could not be found", errorResponse.detail());
            assertEquals(List.of("Resource not found"), errorResponse.errors());
            assertEquals("http://localhost:8080/test", errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    @Test
    void shouldReturnNotFoundWithUnknownPathWhenUriInfoIsNull() throws Exception {
        var uriInfoField = NotFoundExceptionMapper.class.getDeclaredField("uriInfo");
        uriInfoField.setAccessible(true);
        uriInfoField.set(mapper, null);
        var exception = new NotFoundException();

        try (var response = mapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, response.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals("Resource not found", errorResponse.title());
            assertEquals(404, errorResponse.status());
            assertEquals("The requested resource could not be found", errorResponse.detail());
            assertEquals(List.of("Resource not found"), errorResponse.errors());
            assertEquals("unknown", errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }
}
