package com.distasilucas.exception;

import com.distasilucas.model.TransactionType;
import com.distasilucas.model.response.ErrorResponse;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import jakarta.ws.rs.core.UriInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.net.URI;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InvalidFormatExceptionMapperTest {

    @Mock
    private UriInfo uriInfo;

    @InjectMocks
    private InvalidFormatExceptionMapper invalidFormatExceptionMapper;

    @Test
    void shouldHandleInvalidFormatExceptionWithEnum() {
        var fieldName = "type";
        var reference = new JsonMappingException.Reference(null, fieldName);
        var path = List.of(reference);
        var exception = new InvalidFormatException(
                null,
                "Invalid enum value",
                "INVALID_VALUE",
                TransactionType.class
        );
        setPath(exception, path);

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create("http://localhost:8080/api/users"));

        try (var response = invalidFormatExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(400, errorResponse.status());
            assertEquals("Invalid value for field 'type'. Allowed values: [BUY, SELL]", errorResponse.message());
            assertEquals("http://localhost:8080/api/users", errorResponse.path());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    @Test
    void shouldHandleInvalidFormatExceptionWithNonEnumField() {
        var fieldName = "age";
        var reference = new JsonMappingException.Reference(null, fieldName);
        var path = List.of(reference);
        var exception = new InvalidFormatException(
                null,
                "Invalid integer value",
                "invalid",
                Integer.class
        );
        setPath(exception, path);

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create("http://localhost:8080/api/users"));

        try (var response = invalidFormatExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(400, errorResponse.status());
            assertEquals("Invalid value for field 'age'", errorResponse.message());
            assertEquals("http://localhost:8080/api/users", errorResponse.path());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    @Test
    void shouldHandleInvalidFormatExceptionWithNullFieldName() {
        var reference = new JsonMappingException.Reference(null, "");
        var path = List.of(reference);
        var exception = new InvalidFormatException(
                null,
                "Invalid value",
                "invalid",
                String.class
        );
        setPath(exception, path);

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create("http://localhost:8080/api/users"));

        try (var response = invalidFormatExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(400, errorResponse.status());
            assertEquals("Invalid request payload", errorResponse.message());
            assertEquals("http://localhost:8080/api/users", errorResponse.path());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    @Test
    void shouldHandleInvalidFormatExceptionWithBlankFieldName() {
        var reference = new JsonMappingException.Reference(null, "   ");
        var path = List.of(reference);
        var exception = new InvalidFormatException(
                null,
                "Invalid value",
                "invalid",
                String.class
        );
        setPath(exception, path);

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create("http://localhost:8080/api/users"));

        try (var response = invalidFormatExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(400, errorResponse.status());
            assertEquals("Invalid request payload", errorResponse.message());
            assertEquals("http://localhost:8080/api/users", errorResponse.path());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    @Test
    void shouldHandleInvalidFormatExceptionWithNullPath() {
        var exception = new InvalidFormatException(
                null,
                "Invalid value",
                "invalid",
                String.class
        );
        setPath(exception, null);

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create("http://localhost:8080/api/users"));

        try (var response = invalidFormatExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(400, errorResponse.status());
            assertEquals("Invalid request payload", errorResponse.message());
            assertEquals("http://localhost:8080/api/users", errorResponse.path());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    @Test
    void shouldHandleInvalidFormatExceptionWithEmptyPath() {
        var exception = new InvalidFormatException(
                null,
                "Invalid value",
                "invalid",
                String.class
        );
        setPath(exception, Collections.emptyList());

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create("http://localhost:8080/api/users"));

        try (var response = invalidFormatExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(400, errorResponse.status());
            assertEquals("Invalid request payload", errorResponse.message());
            assertEquals("http://localhost:8080/api/users", errorResponse.path());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    @Test
    void shouldHandleInvalidFormatExceptionWithNullTargetType() {
        var fieldName = "unknownField";
        var reference = new JsonMappingException.Reference(null, fieldName);
        var path = List.of(reference);
        var exception = new InvalidFormatException(
                null,
                "Invalid value",
                "invalid",
                null
        );
        setPath(exception, path);

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create("http://localhost:8080/api/users"));

        try (var response = invalidFormatExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(400, errorResponse.status());
            assertEquals("Invalid value for field 'unknownField'", errorResponse.message());
            assertEquals("http://localhost:8080/api/users", errorResponse.path());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    @Test
    void shouldHandleInvalidFormatExceptionWithNullUriInfo() throws Exception {
        var uriInfoField = InvalidFormatExceptionMapper.class.getDeclaredField("uriInfo");
        uriInfoField.setAccessible(true);
        uriInfoField.set(invalidFormatExceptionMapper, null);

        var fieldName = "field";
        var reference = new JsonMappingException.Reference(null, fieldName);
        var path = List.of(reference);
        var exception = new InvalidFormatException(
                null,
                "Invalid value",
                "invalid",
                String.class
        );
        setPath(exception, path);

        try (var response = invalidFormatExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(400, errorResponse.status());
            assertEquals("Invalid value for field 'field'", errorResponse.message());
            assertEquals("unknown", errorResponse.path());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    @Test
    void shouldHandleInvalidFormatExceptionWithMultipleReferencesInPath() {
        var reference1 = new JsonMappingException.Reference(null, "firstField");
        var reference2 = new JsonMappingException.Reference(null, "secondField");
        var path = List.of(reference1, reference2);
        var exception = new InvalidFormatException(
                null,
                "Invalid value",
                "invalid",
                String.class
        );
        setPath(exception, path);

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create("http://localhost:8080/api/users"));

        try (var response = invalidFormatExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(400, errorResponse.status());
            assertEquals("Invalid value for field 'firstField'", errorResponse.message());
            assertEquals("http://localhost:8080/api/users", errorResponse.path());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    private void setPath(InvalidFormatException exception, List<JsonMappingException.Reference> path) {
        try {
            var pathField = JsonMappingException.class.getDeclaredField("_path");
            pathField.setAccessible(true);

            if (path == null) {
                pathField.set(exception, null);
            } else {
                pathField.set(exception, new java.util.LinkedList<>(path));
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to set path", e);
        }
    }
}