package com.distasilucas.exception;

import com.distasilucas.model.response.ErrorResponse;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import lombok.extern.slf4j.Slf4j;

import java.util.Comparator;
import java.util.stream.Collectors;

@Slf4j
@Provider
public class ConstraintViolationExceptionMapper implements ExceptionMapper<ConstraintViolationException> {

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(ConstraintViolationException exception) {
        log.warn("A Constraint violation has occurred", exception);

        var path = uriInfo != null ? uriInfo.getAbsolutePath().toString() : "unknown";
        var message = exception.getConstraintViolations()
                .stream()
                .sorted(Comparator.comparing((ConstraintViolation<?> a) -> a.getPropertyPath().toString())
                        .thenComparing(ConstraintViolation::getMessage))
                .map(ConstraintViolation::getMessage)
                .collect(Collectors.collectingAndThen(
                        Collectors.joining(". "),
                        msg -> msg.isBlank() ? "Unknown error" : msg
                ));

        var errorResponse = new ErrorResponse(400, message, path);

        return Response.status(Response.Status.BAD_REQUEST)
                .entity(errorResponse)
                .build();
    }
}