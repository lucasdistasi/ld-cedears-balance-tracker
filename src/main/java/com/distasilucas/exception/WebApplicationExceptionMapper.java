package com.distasilucas.exception;

import com.distasilucas.model.response.ErrorResponse;
import tools.jackson.core.JacksonException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static com.distasilucas.constants.Constants.DEFAULT_PROBLEM_TYPE;
import static com.distasilucas.constants.Constants.PROBLEM_DETAILS_MEDIA_TYPE;

@Slf4j
@Provider
public class WebApplicationExceptionMapper implements ExceptionMapper<WebApplicationException> {

    @Context
    private UriInfo uriInfo;

    private static final String INVALID_REQUEST_PAYLOAD = "Invalid request payload";

    @Override
    public Response toResponse(WebApplicationException exception) {
        log.info("A WebApplicationException has occurred", exception);

        var path = uriInfo != null ? uriInfo.getAbsolutePath().toString() : "unknown";
        var status = exception.getResponse().getStatus();
        var errors = extractErrors(exception);
        var errorResponse = new ErrorResponse(
                DEFAULT_PROBLEM_TYPE,
                "Invalid data",
                status,
                "The request could not be processed due to invalid data",
                path,
                errors
        );

        return Response.status(status)
                .type(PROBLEM_DETAILS_MEDIA_TYPE)
                .entity(errorResponse)
                .build();
    }

    private List<String> extractErrors(WebApplicationException exception) {
        var cause = exception.getCause();

        if (cause instanceof JacksonException jacksonException) {
            var errors = new ArrayList<String>();

            if (jacksonException.getPath() != null && !jacksonException.getPath().isEmpty()) {
                jacksonException.getPath().forEach(ref -> {
                    var fieldName = ref.getPropertyName();

                    if (fieldName != null && !fieldName.isBlank()) {
                        errors.add(String.format("Invalid value for field '%s'", fieldName));
                    } else {
                        errors.add(INVALID_REQUEST_PAYLOAD);
                    }
                });
            } else {
                errors.add(INVALID_REQUEST_PAYLOAD);
            }

            return errors;
        }

        return Collections.singletonList(INVALID_REQUEST_PAYLOAD);
    }
}
