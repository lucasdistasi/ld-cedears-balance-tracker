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
public class UnhandledExceptionMapper implements ExceptionMapper<Throwable> {

    private final int INTERNAL_SERVER_ERROR = Response.Status.INTERNAL_SERVER_ERROR.getStatusCode();

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(Throwable ex) {
        log.error("An unhandled exception has occurred", ex);
        var path = uriInfo != null ? uriInfo.getAbsolutePath().toString() : "unknown";
        var errors = Collections.singletonList("Unknown error");
        var errorResponse = new ErrorResponse("Unexpected error", INTERNAL_SERVER_ERROR, "Unexpected error", errors, path);

        return Response.status(INTERNAL_SERVER_ERROR)
                .entity(errorResponse)
                .build();
    }
}
