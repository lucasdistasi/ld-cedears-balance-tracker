package com.distasilucas.exception;

import com.distasilucas.model.response.ErrorResponse;
import com.fasterxml.jackson.databind.JsonMappingException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.net.URI;
import java.util.LinkedList;
import java.util.List;

import static com.distasilucas.constants.Constants.DEFAULT_PROBLEM_TYPE;
import static com.distasilucas.constants.Constants.PROBLEM_DETAILS_MEDIA_TYPE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WebApplicationExceptionMapperTest {

    @Mock
    private UriInfo uriInfo;

    @InjectMocks
    private WebApplicationExceptionMapper webApplicationExceptionMapper;

    private static final String PATH = "http://localhost:8080/test";

    @Test
    void shouldReturnBadRequestWhenCauseIsJsonMappingExceptionWithField() {
        var fieldName = "quantity";
        var reference = new JsonMappingException.Reference(null, fieldName);
        var path = List.of(reference);
        var cause = new JsonMappingException(null, "Numeric value out of range of long");
        setPath(cause, path);
        var response = Response.status(Response.Status.BAD_REQUEST).build();
        var exception = new WebApplicationException(cause, response);

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create(PATH));

        try (var result = webApplicationExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) result.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, result.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals("Invalid data", errorResponse.title());
            assertEquals(400, errorResponse.status());
            assertEquals("The request could not be processed due to invalid data", errorResponse.detail());
            assertEquals(List.of("Invalid value for field 'quantity'"), errorResponse.errors());
            assertEquals(PATH, errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, result.getEntity());
        }
    }

    @Test
    void shouldReturnBadRequestWhenCauseIsJsonMappingExceptionWithoutPath() {
        var cause = new JsonMappingException(null, "Some mapping error");
        var response = Response.status(Response.Status.BAD_REQUEST).build();
        var exception = new WebApplicationException(cause, response);

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create(PATH));

        try (var result = webApplicationExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) result.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, result.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals("Invalid data", errorResponse.title());
            assertEquals(400, errorResponse.status());
            assertEquals("The request could not be processed due to invalid data", errorResponse.detail());
            assertEquals(List.of("Invalid request payload"), errorResponse.errors());
            assertEquals(PATH, errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, result.getEntity());
        }
    }

    @Test
    void shouldReturnBadRequestWhenJsonMappingExceptionHasNullPath() {
        var cause = new JsonMappingException(null, "Some mapping error") {
            @Override
            public List<Reference> getPath() {
                return null;
            }
        };
        var response = Response.status(Response.Status.BAD_REQUEST).build();
        var exception = new WebApplicationException(cause, response);

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create(PATH));

        try (var result = webApplicationExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) result.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, result.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals(List.of("Invalid request payload"), errorResponse.errors());
        }
    }

    @Test
    void shouldReturnInvalidPayloadForNullOrBlankJsonFieldNames() {
        var path = List.of(
                new JsonMappingException.Reference(null, 0),
                new JsonMappingException.Reference(null, "   ")
        );
        var cause = new JsonMappingException(null, "Some mapping error");
        path.forEach(cause::prependPath);
        var response = Response.status(Response.Status.BAD_REQUEST).build();
        var exception = new WebApplicationException(cause, response);

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create(PATH));

        try (var result = webApplicationExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) result.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, result.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals(List.of("Invalid request payload", "Invalid request payload"), errorResponse.errors());
        }
    }

    @Test
    void shouldReturnBadRequestWhenCauseIsNotJsonMappingException() {
        var cause = new RuntimeException("Some error");
        var response = Response.status(Response.Status.BAD_REQUEST).build();
        var exception = new WebApplicationException(cause, response);

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create(PATH));

        try (var result = webApplicationExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) result.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, result.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals("Invalid data", errorResponse.title());
            assertEquals(400, errorResponse.status());
            assertEquals("The request could not be processed due to invalid data", errorResponse.detail());
            assertEquals(List.of("Invalid request payload"), errorResponse.errors());
            assertEquals(PATH, errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, result.getEntity());
        }
    }

    @Test
    void shouldReturnBadRequestWhenWebApplicationExceptionHasNoCause() {
        var response = Response.status(Response.Status.BAD_REQUEST).build();
        var exception = new WebApplicationException(response);

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create(PATH));

        try (var result = webApplicationExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) result.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, result.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals("Invalid data", errorResponse.title());
            assertEquals(400, errorResponse.status());
            assertEquals("The request could not be processed due to invalid data", errorResponse.detail());
            assertEquals(List.of("Invalid request payload"), errorResponse.errors());
            assertEquals(PATH, errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, result.getEntity());
        }
    }

    @Test
    void shouldReturnNotFoundWhenCauseIsNotJsonMappingException() {
        var cause = new RuntimeException("Entity not found");
        var response = Response.status(Response.Status.NOT_FOUND).build();
        var exception = new WebApplicationException(cause, response);

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create(PATH));

        try (var result = webApplicationExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) result.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, result.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals("Invalid data", errorResponse.title());
            assertEquals(404, errorResponse.status());
            assertEquals("The request could not be processed due to invalid data", errorResponse.detail());
            assertEquals(List.of("Invalid request payload"), errorResponse.errors());
            assertEquals(PATH, errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, result.getEntity());
        }
    }

    @Test
    void shouldReturnBadRequestWithUnknownPathWhenUriInfoIsNull() throws Exception {
        var uriInfoField = WebApplicationExceptionMapper.class.getDeclaredField("uriInfo");
        uriInfoField.setAccessible(true);
        uriInfoField.set(webApplicationExceptionMapper, null);

        var fieldName = "quantity";
        var reference = new JsonMappingException.Reference(null, fieldName);
        var path = List.of(reference);
        var cause = new JsonMappingException(null, "Numeric value out of range of long");
        setPath(cause, path);
        var response = Response.status(Response.Status.BAD_REQUEST).build();
        var exception = new WebApplicationException(cause, response);

        try (var result = webApplicationExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) result.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, result.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals("Invalid data", errorResponse.title());
            assertEquals(400, errorResponse.status());
            assertEquals("The request could not be processed due to invalid data", errorResponse.detail());
            assertEquals(List.of("Invalid value for field 'quantity'"), errorResponse.errors());
            assertEquals("unknown", errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, result.getEntity());
        }
    }

    private void setPath(JsonMappingException exception, List<JsonMappingException.Reference> path) {
        try {
            var pathField = JsonMappingException.class.getDeclaredField("_path");
            pathField.setAccessible(true);

            if (path == null) {
                pathField.set(exception, null);
            } else {
                pathField.set(exception, new LinkedList<>(path));
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to set instance", e);
        }
    }
}
