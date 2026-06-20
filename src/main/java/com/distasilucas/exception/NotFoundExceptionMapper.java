package com.distasilucas.exception;

import com.distasilucas.model.response.ErrorResponse;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import lombok.extern.slf4j.Slf4j;

import java.util.Collections;

@Slf4j
@Provider
public class NotFoundExceptionMapper implements ExceptionMapper<NotFoundException> {

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(NotFoundException exception) {
        var path = uriInfo != null ? uriInfo.getAbsolutePath().toString() : "unknown";
        log.info("A NotFoundException has occurred for path: {}", path);

        var errorResponse = new ErrorResponse(
                "Resource not found",
                Response.Status.NOT_FOUND.getStatusCode(),
                "The requested resource could not be found",
                Collections.singletonList("Resource not found"),
                path
        );

        return Response.status(Response.Status.NOT_FOUND)
                .entity(errorResponse)
                .build();
    }
}
