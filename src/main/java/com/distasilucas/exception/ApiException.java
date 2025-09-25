package com.distasilucas.exception;

import jakarta.ws.rs.core.Response;
import lombok.Getter;

@Getter
public class ApiException extends RuntimeException {

    private final int statusCode;

    public ApiException(String message, Response.Status statusCode) {
        super(message);
        this.statusCode = statusCode.getStatusCode();
    }

    public ApiException(String message, Response.Status statusCode, Throwable cause) {
        super(message, cause);
        this.statusCode = statusCode.getStatusCode();
    }
}
