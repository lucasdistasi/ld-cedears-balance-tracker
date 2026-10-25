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

import static com.distasilucas.constants.Constants.DEFAULT_PROBLEM_TYPE;
import static com.distasilucas.constants.Constants.PROBLEM_DETAILS_MEDIA_TYPE;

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
                DEFAULT_PROBLEM_TYPE,
                Response.Status.CONFLICT.getReasonPhrase(),
                Response.Status.CONFLICT.getStatusCode(),
                "The resource was modified by another transaction. Please retry.",
                path,
                Collections.singletonList("Concurrent modification detected")
        );

        return Response.status(Response.Status.CONFLICT)
                .type(PROBLEM_DETAILS_MEDIA_TYPE)
                .entity(errorResponse)
                .build();
    }
}
