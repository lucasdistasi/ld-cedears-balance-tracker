package com.distasilucas.model.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Standardized error response based on RFC 9457 (Problem Details for HTTP APIs)")
public record ErrorResponse(
        @Schema(
                description = "A URI reference that identifies the problem type. If omitted, it defaults to about:blank.",
                examples = "about:blank",
                format = "uri-reference"
        )
        String type,

        @Schema(
                description = "A short, human-readable summary of the HTTP status code.",
                examples = "Not Found"
        )
        String title,

        @Schema(description = "The HTTP status code for this occurrence of the problem.", examples = "400")
        int status,

        @Schema(
                description = "A detailed explanation specific to this occurrence of the problem.",
                examples = "Invalid fields."
        )
        String detail,

        @Schema(
                description = "A URI reference that identifies the specific occurrence of the problem.",
                examples = "/v1/transactions"
        )
        String instance,

        @Schema(
                description = "List of specific validation or domain errors related to the request.",
                examples = "[\"Required parameter 'karat' is not present.\"]"
        )
        List<String> errors
) {
}
