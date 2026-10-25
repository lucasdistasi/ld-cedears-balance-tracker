package com.distasilucas.exception;

import com.distasilucas.model.response.ErrorResponse;
import jakarta.ws.rs.ProcessingException;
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
public class ProcessingExceptionMapper implements ExceptionMapper<ProcessingException> {

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(ProcessingException exception) {
        log.error("A ProcessingException has occurred - downstream service unreachable", exception);

        var path = uriInfo != null ? uriInfo.getAbsolutePath().toString() : "unknown";
        var errorResponse = new ErrorResponse(
                DEFAULT_PROBLEM_TYPE,
                "Bad Gateway",
                Response.Status.BAD_GATEWAY.getStatusCode(),
                "Could not communicate with downstream service",
                path,
                Collections.singletonList("Downstream service unavailable")
        );

        return Response.status(Response.Status.BAD_GATEWAY)
                .type(PROBLEM_DETAILS_MEDIA_TYPE)
                .entity(errorResponse)
                .build();
    }
}
