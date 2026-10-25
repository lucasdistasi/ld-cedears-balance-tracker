package com.distasilucas.exception;

import com.distasilucas.model.response.ErrorResponse;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static com.distasilucas.constants.Constants.DEFAULT_PROBLEM_TYPE;
import static com.distasilucas.constants.Constants.PROBLEM_DETAILS_MEDIA_TYPE;

@Slf4j
@Provider
public class InvalidFormatExceptionMapper implements ExceptionMapper<InvalidFormatException> {

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(InvalidFormatException exception) {
        log.info("An InvalidFormatException has occurred", exception);

        var path = uriInfo != null ? uriInfo.getAbsolutePath().toString() : "unknown";
        List<String> errors = new ArrayList<>();

        if (exception.getPath() != null && !exception.getPath().isEmpty()) {
            exception.getPath().forEach(ref -> {
                var fieldName = ref.getFieldName();

                if (fieldName != null && !fieldName.isBlank()) {
                    var targetType = exception.getTargetType();

                    if (targetType != null && targetType.isEnum()) {
                        var enumConstants = targetType.getEnumConstants();
                        var allowed = String.join(", ", Arrays.stream(enumConstants).map(Object::toString).toList());
                        errors.add(String.format("Invalid value for field '%s'. Allowed values: [%s]", fieldName, allowed));
                    } else {
                        errors.add(String.format("Invalid value for field '%s'", fieldName));
                    }
                } else {
                    errors.add("Invalid request payload");
                }
            });
        } else {
            errors.add("Invalid request payload");
        }

        var errorResponse = new ErrorResponse(
            DEFAULT_PROBLEM_TYPE,
            "Invalid data",
            Response.Status.BAD_REQUEST.getStatusCode(),
            "One or more fields could not be deserialized due to invalid format or type",
            path,
            errors
        );

        return Response.status(Response.Status.BAD_REQUEST)
                .type(PROBLEM_DETAILS_MEDIA_TYPE)
                .entity(errorResponse)
                .build();
    }
}
