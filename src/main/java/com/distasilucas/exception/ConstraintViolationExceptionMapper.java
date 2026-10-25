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

import static com.distasilucas.constants.Constants.CONSTRAINT_VIOLATION_DETAIL;
import static com.distasilucas.constants.Constants.DEFAULT_PROBLEM_TYPE;
import static com.distasilucas.constants.Constants.PROBLEM_DETAILS_MEDIA_TYPE;

@Slf4j
@Provider
public class ConstraintViolationExceptionMapper implements ExceptionMapper<ConstraintViolationException> {

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(ConstraintViolationException exception) {
        log.info("A Constraint violation has occurred", exception);

        var path = uriInfo != null ? uriInfo.getAbsolutePath().toString() : "unknown";
        var errors = exception.getConstraintViolations()
                .stream()
                .sorted(Comparator.comparing((ConstraintViolation<?> a) -> a.getPropertyPath().toString())
                        .thenComparing(ConstraintViolation::getMessage))
                .map(ConstraintViolation::getMessage)
                .toList();
        var errorResponse = new ErrorResponse(
                DEFAULT_PROBLEM_TYPE,
                "Invalid data",
                400,
                CONSTRAINT_VIOLATION_DETAIL,
                path,
                errors
        );

        return Response.status(Response.Status.BAD_REQUEST)
                .type(PROBLEM_DETAILS_MEDIA_TYPE)
                .entity(errorResponse)
                .build();
    }
}
