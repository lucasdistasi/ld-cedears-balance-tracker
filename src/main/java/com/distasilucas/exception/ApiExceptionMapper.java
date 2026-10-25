package com.distasilucas.exception;

import com.distasilucas.model.response.ErrorResponse;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;

import java.util.Collections;

import static com.distasilucas.constants.Constants.DEFAULT_PROBLEM_TYPE;
import static com.distasilucas.constants.Constants.PROBLEM_DETAILS_MEDIA_TYPE;

@Slf4j
@Provider
public class ApiExceptionMapper implements ExceptionMapper<ApiException> {

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(ApiException exception) {
        var status = Response.Status.fromStatusCode(exception.getStatusCode());

        if (status != null && status.getFamily() == Response.Status.Family.SERVER_ERROR) {
            log.error("An ApiException has occurred", exception);
        } else {
            log.info("An ApiException has occurred", exception);
        }

        var statusCode = status != null ? status.getStatusCode() : exception.getStatusCode();
        var errorResponse = getErrorResponse(exception, status, statusCode);

        return Response.status(statusCode)
                .type(PROBLEM_DETAILS_MEDIA_TYPE)
                .entity(errorResponse)
                .build();
    }

    private ErrorResponse getErrorResponse(ApiException exception, Response.Status status, int statusCode) {
        var reasonPhrase = status != null ? status.getReasonPhrase() : "UNKNOWN";
        var path = uriInfo != null ? uriInfo.getAbsolutePath().toString() : "unknown";
        var message = exception.getMessage() != null && !exception.getMessage().isBlank() ?
                exception.getMessage() :
                "Unknown error";

        return new ErrorResponse(
                DEFAULT_PROBLEM_TYPE,
                reasonPhrase,
                statusCode,
                exception.getDetail(),
                path,
                Collections.singletonList(message)
        );
    }
}
