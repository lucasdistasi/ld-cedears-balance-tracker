package com.distasilucas.exception;

import com.distasilucas.model.response.ErrorResponse;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import lombok.extern.slf4j.Slf4j;

import java.util.Collections;

@Slf4j
@Provider
public class ApiExceptionHandler implements ExceptionMapper<ApiException> {

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(ApiException exception) {
        log.info("An ApiException has occurred", exception);

        var statusCode = exception.getStatusCode();
        var status = Response.Status.fromStatusCode(statusCode);
        var reasonPhrase = status != null ? status.getReasonPhrase() : "UNKNOWN";
        var path = uriInfo != null ? uriInfo.getAbsolutePath().toString() : "unknown";
        var message = exception.getMessage() != null && !exception.getMessage().isBlank() ? exception.getMessage() : "Unknown error";
        var errorResponse = new ErrorResponse(reasonPhrase, statusCode, exception.getDetail(), Collections.singletonList(message), path);

        return Response.status(statusCode)
                .entity(errorResponse)
                .build();
    }
}
