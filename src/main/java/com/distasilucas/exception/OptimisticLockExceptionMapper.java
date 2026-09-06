package com.distasilucas.exception;

import com.distasilucas.model.response.ErrorResponse;
import jakarta.persistence.OptimisticLockException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import lombok.extern.slf4j.Slf4j;

import java.util.Collections;

@Slf4j
@Provider
public class OptimisticLockExceptionMapper implements ExceptionMapper<OptimisticLockException> {

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(OptimisticLockException exception) {
        log.warn("An OptimisticLockException has occurred", exception);

        var path = uriInfo != null ? uriInfo.getAbsolutePath().toString() : "unknown";
        var errorResponse = new ErrorResponse(
                Response.Status.CONFLICT.getReasonPhrase(),
                Response.Status.CONFLICT.getStatusCode(),
                "The resource was modified by another transaction. Please retry.",
                Collections.singletonList("Concurrent modification detected"),
                path
        );

        return Response.status(Response.Status.CONFLICT)
                .entity(errorResponse)
                .build();
    }
}
