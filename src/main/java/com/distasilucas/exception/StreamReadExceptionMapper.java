package com.distasilucas.exception;

import com.distasilucas.model.response.ErrorResponse;
import tools.jackson.core.exc.StreamReadException;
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
public class StreamReadExceptionMapper implements ExceptionMapper<StreamReadException> {

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(StreamReadException exception) {
        log.info("A StreamReadException has occurred", exception);

        var path = uriInfo != null ? uriInfo.getAbsolutePath().toString() : "unknown";
        var errorResponse = new ErrorResponse(
                DEFAULT_PROBLEM_TYPE,
                "Malformed JSON request",
                Response.Status.BAD_REQUEST.getStatusCode(),
                "The request body could not be parsed as valid JSON",
                path,
                Collections.singletonList("Could not parse request body")
        );

        return Response.status(Response.Status.BAD_REQUEST)
                .type(PROBLEM_DETAILS_MEDIA_TYPE)
                .entity(errorResponse)
                .build();
    }
}
