package com.distasilucas.resource.api;

import com.distasilucas.model.request.TransactionRequest;
import com.distasilucas.model.response.ErrorResponse;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.ExampleObject;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/v1/transactions")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Transaction Resource", description = "Endpoints for processing cedear transactions")
public interface TransactionResourceAPI {

    @Operation(summary = "Save a transaction")
    @RequestBody(
            description = "Transaction payload to process",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = TransactionRequest.class),
                    examples = @ExampleObject(
                            name = "Buy transaction with taxes",
                            value = """
                                    {
                                      "ticker": "SPY",
                                      "quantity": 10,
                                      "type": "BUY",
                                      "subtotal": 1500.00,
                                      "taxes": {
                                        "IVA": 50.00,
                                        "commission": 15.00
                                      },
                                      "brokerId": "d290f1ee-6c54-4b01-90e6-d701748f0851",
                                      "date": "2024-01-15T10:30:00"
                                    }
                                    """
                    )
            )
    )
    @APIResponse(
            responseCode = "201",
            description = "Transaction processed successfully"
    )
    @APIResponse(
            responseCode = "400",
            description = "Invalid request — validation, format or data error",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(implementation = ErrorResponse.class),
                    examples = {
                            @ExampleObject(
                                    name = "Validation error",
                                    value = """
                                            {
                                              "type": "about:blank",
                                              "title": "Invalid data",
                                              "status": 400,
                                              "detail": "Validation failed for request body, request parameters or path variables",
                                              "errors": ["Ticker cannot be blank", "Quantity must be a positive number"],
                                              "instance": "http://localhost:8055/v1/transactions"
                                            }
                                            """
                            ),
                            @ExampleObject(
                                    name = "Invalid format",
                                    value = """
                                            {
                                              "type": "about:blank",
                                              "title": "Invalid data",
                                              "status": 400,
                                              "detail": "One or more fields could not be deserialized due to invalid format or type",
                                              "errors": ["Invalid value for field 'type'. Allowed values: [BUY, SELL]"],
                                              "instance": "http://localhost:8055/v1/transactions"
                                            }
                                            """
                            ),
                            @ExampleObject(
                                    name = "Invalid data in body",
                                    value = """
                                            {
                                              "type": "about:blank",
                                              "title": "Invalid data",
                                              "status": 400,
                                              "detail": "The request could not be processed due to invalid data",
                                              "errors": ["Invalid value for field 'quantity'"],
                                              "instance": "http://localhost:8055/v1/transactions"
                                            }
                                            """
                            )
                    }
            )
    )
    @APIResponse(
            responseCode = "404",
            description = "Related resource (e.g. broker or cedear) not found",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(implementation = ErrorResponse.class),
                    examples = @ExampleObject(
                            name = "Broker not found",
                            value = """
                                    {
                                      "type": "about:blank",
                                      "title": "Not Found",
                                      "status": 404,
                                      "errors": ["Broker with id 'd290f1ee-6c54-4b01-90e6-d701748f0851' not found"],
                                      "instance": "http://localhost:8055/v1/transactions"
                                    }
                                    """
                    )
            )
    )
    @APIResponse(
            responseCode = "500",
            description = "Unexpected error",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(implementation = ErrorResponse.class),
                    examples = @ExampleObject(
                            name = "Unexpected error",
                            value = """
                                    {
                                      "type": "about:blank",
                                      "title": "Unexpected error",
                                      "status": 500,
                                      "detail": "Unexpected error",
                                      "errors": ["Unknown error"],
                                      "instance": "http://localhost:8055/v1/transactions"
                                    }
                                    """
                    )
            )
    )
    @POST
    Response saveTransaction(@Valid TransactionRequest transactionRequest);
}
