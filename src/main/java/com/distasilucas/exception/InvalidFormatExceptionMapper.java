package com.distasilucas.exception;

import com.distasilucas.model.response.ErrorResponse;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Provider
public class InvalidFormatExceptionMapper implements ExceptionMapper<InvalidFormatException> {

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(InvalidFormatException exception) {
        log.warn("An InvalidFormatException has occurred", exception);

        var path = uriInfo != null ? uriInfo.getAbsolutePath().toString() : "unknown";
        var message = "Invalid request payload";

        if (exception.getPath() != null && !exception.getPath().isEmpty()) {
            // TODO - return list of errors
            var ref = exception.getPath().getFirst();
            var fieldName = ref.getFieldName();

            if (fieldName != null && !fieldName.isBlank()) {
                var targetType = exception.getTargetType();

                if (targetType != null && targetType.isEnum()) {
                    var enumConstants = targetType.getEnumConstants();
                    var allowed = String.join(", ", java.util.Arrays.stream(enumConstants).map(Object::toString).toList());
                    message = String.format("Invalid value for field '%s'. Allowed values: [%s]", fieldName, allowed);
                } else {
                    message = String.format("Invalid value for field '%s'", fieldName);
                }
            }
        }

        var errorResponse = new ErrorResponse(Response.Status.BAD_REQUEST.getStatusCode(), message, path);

        return Response.status(Response.Status.BAD_REQUEST)
                .type(MediaType.APPLICATION_JSON)
                .entity(errorResponse)
                .build();
    }
}
