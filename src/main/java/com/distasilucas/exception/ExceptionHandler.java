package com.distasilucas.exception;

import com.distasilucas.model.response.ErrorResponse;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Provider
public class ExceptionHandler extends BaseExceptionHandler implements ExceptionMapper<Throwable> {

    @Override
    public Response toResponse(Throwable exception) {
        log.error("An unhandled exception has occurred", exception);

        var path = uriInfo != null ? uriInfo.getAbsolutePath().toString() : "unknown";
        var errorResponse = new ErrorResponse(INTERNAL_SERVER_ERROR, "Unexpected error", path);

        return Response.status(INTERNAL_SERVER_ERROR)
                .entity(errorResponse)
                .type(MediaType.APPLICATION_JSON)
                .build();
    }
}
