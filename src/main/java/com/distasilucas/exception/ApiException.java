package com.distasilucas.exception;

import jakarta.ws.rs.core.Response;
import lombok.Getter;

@Getter
public class ApiException extends RuntimeException {

    private final int statusCode;
    private final String detail;
    private final String title;

    public ApiException(String message, Response.Status statusCode) {
        super(message);
        this.statusCode = statusCode.getStatusCode();
        this.detail = null;
        this.title = statusCode.getReasonPhrase();
    }

    public ApiException(String message, String detail, Response.Status statusCode) {
        super(message);
        this.detail = detail;
        this.statusCode = statusCode.getStatusCode();
        this.title = statusCode.getReasonPhrase();
    }

    public ApiException(String message, Response.Status statusCode, Throwable cause) {
        super(message, cause);
        this.statusCode = statusCode.getStatusCode();
        this.detail = null;
        this.title = statusCode.getReasonPhrase();
    }

    public ApiException(String message, Throwable cause) {
        this(message, Response.Status.INTERNAL_SERVER_ERROR, cause);
    }
}
