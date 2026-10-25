package com.distasilucas.exception;

import com.distasilucas.model.response.ErrorResponse;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import jakarta.ws.rs.core.UriInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.net.URI;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import static com.distasilucas.constants.Constants.CONSTRAINT_VIOLATION_DETAIL;
import static com.distasilucas.constants.Constants.DEFAULT_PROBLEM_TYPE;
import static com.distasilucas.constants.Constants.PROBLEM_DETAILS_MEDIA_TYPE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConstraintViolationExceptionMapperTest {

    @Mock
    private UriInfo uriInfo;

    @InjectMocks
    private ConstraintViolationExceptionMapper constraintViolationExceptionMapper;

    @Test
    void shouldHandleConstraintViolationExceptionWithOneMessage() {
        var violation = createMockViolation("email", "must be a valid email");
        var violations = Set.of(violation);
        var exception = new ConstraintViolationException(violations);

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create("http://localhost:8080/test"));

        try (var response = constraintViolationExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, response.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals("Invalid data", errorResponse.title());
            assertEquals(400, errorResponse.status());
            assertEquals(CONSTRAINT_VIOLATION_DETAIL, errorResponse.detail());
            assertEquals(List.of("must be a valid email"), errorResponse.errors());
            assertEquals("http://localhost:8080/test", errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    @Test
    void shouldHandleConstraintViolationExceptionWithMoreMessages() {
        var violation1 = createMockViolation("email", "must be a valid email");
        var violation2 = createMockViolation("name", "must not be blank");
        var violation3 = createMockViolation("age", "must be greater than 0");
        var violations = Set.of(violation1, violation2, violation3);
        var exception = new ConstraintViolationException(violations);

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create("http://localhost:8080/test"));

        try (var response = constraintViolationExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, response.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            var expectedErrors = List.of("must be greater than 0", "must be a valid email", "must not be blank");

            assertEquals("Invalid data", errorResponse.title());
            assertEquals(400, errorResponse.status());
            assertEquals(CONSTRAINT_VIOLATION_DETAIL, errorResponse.detail());
            assertEquals(expectedErrors, errorResponse.errors());
            assertEquals("http://localhost:8080/test", errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    @Test
    void shouldHandleConstraintViolationExceptionWithNullUriInfo() throws Exception {
        Field uriInfoField = ConstraintViolationExceptionMapper.class.getDeclaredField("uriInfo");
        uriInfoField.setAccessible(true);
        uriInfoField.set(constraintViolationExceptionMapper, null);
        var violation = createMockViolation("field", "validation failed");
        var violations = Set.of(violation);

        var exception = new ConstraintViolationException(violations);

        try (var response = constraintViolationExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, response.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals("Invalid data", errorResponse.title());
            assertEquals(400, errorResponse.status());
            assertEquals(CONSTRAINT_VIOLATION_DETAIL, errorResponse.detail());
            assertEquals(List.of("validation failed"), errorResponse.errors());
            assertEquals("unknown", errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    @Test
    void shouldHandleConstraintViolationExceptionWithDefaultConstraintViolation() {
        var exception = new ConstraintViolationException(Collections.emptySet());

        when(uriInfo.getAbsolutePath()).thenReturn(URI.create("http://localhost:8080/test"));

        try (var response = constraintViolationExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, response.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            assertEquals("Invalid data", errorResponse.title());
            assertEquals(400, errorResponse.status());
            assertEquals(CONSTRAINT_VIOLATION_DETAIL, errorResponse.detail());
            assertEquals(Collections.emptyList(), errorResponse.errors());
            assertEquals("http://localhost:8080/test", errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    @Test
    void shouldHandleConstraintViolationExceptionWithProperSort() {
        var violation1 = createMockViolation("zField", "error A");
        var violation2 = createMockViolation("aField", "error Z");
        var violation3 = createMockViolation("aField", "error A");
        var violation4 = createMockViolation("mField", "error M");
        var violations = Set.of(violation1, violation2, violation3, violation4);
        var exception = new ConstraintViolationException(violations);
        
        when(uriInfo.getAbsolutePath()).thenReturn(URI.create("http://localhost:8080/test"));
        
        try (var response = constraintViolationExceptionMapper.toResponse(exception)) {
            var errorResponse = (ErrorResponse) response.getEntity();

            assertEquals(PROBLEM_DETAILS_MEDIA_TYPE, response.getMediaType().toString());
            assertEquals(DEFAULT_PROBLEM_TYPE, errorResponse.type());
            var expectedErrors = List.of("error A", "error Z", "error M", "error A");

            assertEquals("Invalid data", errorResponse.title());
            assertEquals(400, errorResponse.status());
            assertEquals(CONSTRAINT_VIOLATION_DETAIL, errorResponse.detail());
            assertEquals(expectedErrors, errorResponse.errors());
            assertEquals("http://localhost:8080/test", errorResponse.instance());
            assertInstanceOf(ErrorResponse.class, response.getEntity());
        }
    }

    private ConstraintViolation<?> createMockViolation(String propertyPath, String message) {
        ConstraintViolation<?> violation = mock(ConstraintViolation.class);
        Path path = mock(Path.class);

        when(path.toString()).thenReturn(propertyPath);
        when(violation.getPropertyPath()).thenReturn(path);
        when(violation.getMessage()).thenReturn(message);

        return violation;
    }
}
