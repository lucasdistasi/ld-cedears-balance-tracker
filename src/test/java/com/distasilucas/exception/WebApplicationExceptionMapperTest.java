package com.distasilucas.exception;

import com.distasilucas.model.response.ErrorResponse;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.core.exc.InputCoercionException;
import tools.jackson.databind.DatabindException;

import java.net.URI;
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
    void shouldReturnBadRequestWhenCauseIsDatabindExceptionWithField() {
        var fieldName = "quantity";
        var reference = new JacksonException.Reference(null, fieldName);
        var path = List.of(reference);
        var cause = newDatabindException("Numeric value out of range of long");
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
    void shouldReturnBadRequestWhenCauseIsInputCoercionExceptionWithField() {
        var cause = new InputCoercionException(
                null,
                "Numeric value out of range of long",
                JsonToken.VALUE_NUMBER_INT,
                Long.class
        );
        cause.prependPath(null, "quantity");
        var response = Response.status(Response.Status.BAD_REQUEST).build();
        var exception = new WebApplicationException(cause, response);

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create(PATH));

        try (var result = webApplicationExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) result.getEntity();

            assertEquals(List.of("Invalid value for field 'quantity'"), errorResponse.errors());
        }
    }

    @Test
    void shouldReturnBadRequestWhenCauseIsDatabindExceptionWithoutPath() {
        var cause = newDatabindException("Some mapping error");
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
    void shouldReturnBadRequestWhenDatabindExceptionHasNullPath() {
        var cause = new NullPathDatabindException();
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
                new JacksonException.Reference(null, 0),
                new JacksonException.Reference(null, "   ")
        );
        var cause = newDatabindException("Some mapping error");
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
    void shouldReturnBadRequestWhenCauseIsNotJacksonException() {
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
    void shouldReturnNotFoundWhenCauseIsNotJacksonException() {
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
        var reference = new JacksonException.Reference(null, fieldName);
        var path = List.of(reference);
        var cause = newDatabindException("Numeric value out of range of long");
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

    private void setPath(JacksonException exception, List<JacksonException.Reference> path) {
        for (int i = path.size() - 1; i >= 0; i--) {
            var reference = path.get(i);
            if (reference.getPropertyName() == null) {
                exception.prependPath(reference.from(), reference.getIndex());
            } else {
                exception.prependPath(reference.from(), reference.getPropertyName());
            }
        }
    }

    private DatabindException newDatabindException(String message) {
        return DatabindException.from((JsonParser) null, message);
    }

    private static class NullPathDatabindException extends DatabindException {
        private NullPathDatabindException() {
            super("Some mapping error");
        }

        @Override
        public List<JacksonException.Reference> getPath() {
            return null;
        }
    }
}
