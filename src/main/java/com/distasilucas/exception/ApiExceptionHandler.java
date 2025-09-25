package com.distasilucas.exception;

import com.distasilucas.model.response.ErrorResponse;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Provider
public class ApiExceptionHandler implements ExceptionMapper<ApiException> {

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(ApiException exception) {
        log.warn("An ApiException has occurred", exception);

        var statusCode = exception.getStatusCode();
        var path = uriInfo != null ? uriInfo.getAbsolutePath().toString() : "unknown";
        var errorResponse = new ErrorResponse(statusCode, exception.getMessage(), path);

        return Response.status(statusCode)
                .entity(errorResponse)
                .type(MediaType.APPLICATION_JSON)
                .build();
    }
}
