package com.distasilucas.model.response;

public record ErrorResponse(
        int status,
        String message,
        String path
) {
}
