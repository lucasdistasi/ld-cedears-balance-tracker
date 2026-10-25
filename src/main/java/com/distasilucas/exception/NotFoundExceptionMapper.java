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

import static com.distasilucas.constants.Constants.DEFAULT_PROBLEM_TYPE;
import static com.distasilucas.constants.Constants.PROBLEM_DETAILS_MEDIA_TYPE;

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
                DEFAULT_PROBLEM_TYPE,
                "Resource not found",
                Response.Status.NOT_FOUND.getStatusCode(),
                "The requested resource could not be found",
                path,
                Collections.singletonList("Resource not found")
        );

        return Response.status(Response.Status.NOT_FOUND)
                .type(PROBLEM_DETAILS_MEDIA_TYPE)
                .entity(errorResponse)
                .build();
    }
}
