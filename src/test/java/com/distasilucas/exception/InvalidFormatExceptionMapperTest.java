package com.distasilucas.exception;

import com.distasilucas.model.TransactionType;
import com.distasilucas.model.response.ErrorResponse;
import jakarta.ws.rs.core.UriInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.InvalidFormatException;

import java.net.URI;
import java.util.Collections;
import java.util.List;

import static com.distasilucas.constants.Constants.DEFAULT_PROBLEM_TYPE;
import static com.distasilucas.constants.Constants.PROBLEM_DETAILS_MEDIA_TYPE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InvalidFormatExceptionMapperTest {

    @Mock
    private UriInfo uriInfo;

    @InjectMocks
    private InvalidFormatExceptionMapper invalidFormatExceptionMapper;

    private static final String EXPECTED_DETAIL = "One or more fields could not be deserialized due to invalid format or type";
    private static final String PATH = "http://localhost:8080/test";

    @Test
    void shouldHandleInvalidFormatExceptionWithEnum() {
        var fieldName = "type";
        var reference = new JacksonException.Reference(null, fieldName);
        var path = List.of(reference);
        var exception = new InvalidFormatException(
                null,
                "Invalid enum value",
                "INVALID_VALUE",
                TransactionType.class
        );
        setPath(exception, path);

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create(PATH));

        try (var response = invalidFormatExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, response.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals("Invalid data", errorResponse.title());
            assertEquals(400, errorResponse.status());
            assertEquals(EXPECTED_DETAIL, errorResponse.detail());
            assertEquals(List.of("Invalid value for field 'type'. Allowed values: [BUY, SELL]"), errorResponse.errors());
            assertEquals(PATH, errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    @Test
    void shouldHandleInvalidFormatExceptionWithNonEnumField() {
        var fieldName = "age";
        var reference = new JacksonException.Reference(null, fieldName);
        var path = List.of(reference);
        var exception = new InvalidFormatException(
                null,
                "Invalid integer value",
                "invalid",
                Integer.class
        );
        setPath(exception, path);

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create(PATH));

        try (var response = invalidFormatExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, response.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals("Invalid data", errorResponse.title());
            assertEquals(400, errorResponse.status());
            assertEquals(EXPECTED_DETAIL, errorResponse.detail());
            assertEquals(List.of("Invalid value for field 'age'"), errorResponse.errors());
            assertEquals(PATH, errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    @Test
    void shouldHandleInvalidFormatExceptionWithNullFieldName() {
        var reference = new JacksonException.Reference(null, 0);
        var path = List.of(reference);
        var exception = new InvalidFormatException(
                null,
                "Invalid value",
                "invalid",
                String.class
        );
        setPath(exception, path);

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create(PATH));

        try (var response = invalidFormatExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, response.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals("Invalid data", errorResponse.title());
            assertEquals(400, errorResponse.status());
            assertEquals(EXPECTED_DETAIL, errorResponse.detail());
            assertEquals(List.of("Invalid request payload"), errorResponse.errors());
            assertEquals(PATH, errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    @Test
    void shouldHandleInvalidFormatExceptionWithBlankFieldName() {
        var reference = new JacksonException.Reference(null, "   ");
        var path = List.of(reference);
        var exception = new InvalidFormatException(
                null,
                "Invalid value",
                "invalid",
                String.class
        );
        setPath(exception, path);

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create(PATH));

        try (var response = invalidFormatExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, response.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals("Invalid data", errorResponse.title());
            assertEquals(400, errorResponse.status());
            assertEquals(EXPECTED_DETAIL, errorResponse.detail());
            assertEquals(List.of("Invalid request payload"), errorResponse.errors());
            assertEquals(PATH, errorResponse.instance());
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

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create(PATH));

        try (var response = invalidFormatExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, response.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals("Invalid data", errorResponse.title());
            assertEquals(400, errorResponse.status());
            assertEquals(EXPECTED_DETAIL, errorResponse.detail());
            assertEquals(List.of("Invalid request payload"), errorResponse.errors());
            assertEquals(PATH, errorResponse.instance());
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

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create(PATH));

        try (var response = invalidFormatExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, response.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals("Invalid data", errorResponse.title());
            assertEquals(400, errorResponse.status());
            assertEquals(EXPECTED_DETAIL, errorResponse.detail());
            assertEquals(List.of("Invalid request payload"), errorResponse.errors());
            assertEquals(PATH, errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    @Test
    void shouldHandleInvalidFormatExceptionWithNullTargetType() {
        var fieldName = "unknownField";
        var reference = new JacksonException.Reference(null, fieldName);
        var path = List.of(reference);
        var exception = new InvalidFormatException(
                null,
                "Invalid value",
                "invalid",
                null
        );
        setPath(exception, path);

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create(PATH));

        try (var response = invalidFormatExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, response.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals("Invalid data", errorResponse.title());
            assertEquals(400, errorResponse.status());
            assertEquals(EXPECTED_DETAIL, errorResponse.detail());
            assertEquals(List.of("Invalid value for field 'unknownField'"), errorResponse.errors());
            assertEquals(PATH, errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    @Test
    void shouldHandleInvalidFormatExceptionWithNullUriInfo() throws Exception {
        var uriInfoField = InvalidFormatExceptionMapper.class.getDeclaredField("uriInfo");
        uriInfoField.setAccessible(true);
        uriInfoField.set(invalidFormatExceptionMapper, null);

        var fieldName = "field";
        var reference = new JacksonException.Reference(null, fieldName);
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

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, response.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals("Invalid data", errorResponse.title());
            assertEquals(400, errorResponse.status());
            assertEquals(EXPECTED_DETAIL, errorResponse.detail());
            assertEquals(List.of("Invalid value for field 'field'"), errorResponse.errors());
            assertEquals("unknown", errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    @Test
    void shouldHandleInvalidFormatExceptionWithMultipleReferencesInPath() {
        var reference1 = new JacksonException.Reference(null, "firstField");
        var reference2 = new JacksonException.Reference(null, "secondField");
        var path = List.of(reference1, reference2);
        var exception = new InvalidFormatException(
                null,
                "Invalid value",
                "invalid",
                String.class
        );
        setPath(exception, path);

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create(PATH));

        try (var response = invalidFormatExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, response.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals("Invalid data", errorResponse.title());
            assertEquals(400, errorResponse.status());
            assertEquals(EXPECTED_DETAIL, errorResponse.detail());
            assertEquals(List.of("Invalid value for field 'firstField'", "Invalid value for field 'secondField'"), errorResponse.errors());
            assertEquals(PATH, errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    private void setPath(InvalidFormatException exception, List<JacksonException.Reference> path) {
        if (path == null) {
            return;
        }

        for (int i = path.size() - 1; i >= 0; i--) {
            var reference = path.get(i);
            if (reference.getPropertyName() == null) {
                exception.prependPath(reference.from(), reference.getIndex());
            } else {
                exception.prependPath(reference.from(), reference.getPropertyName());
            }
        }
    }
}
