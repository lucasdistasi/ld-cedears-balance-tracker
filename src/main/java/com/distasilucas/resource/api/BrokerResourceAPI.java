package com.distasilucas.resource.api;

import com.distasilucas.model.request.BrokerRequest;
import com.distasilucas.model.response.BrokerManagementResponse;
import com.distasilucas.model.response.ErrorResponse;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.ExampleObject;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.hibernate.validator.constraints.UUID;

@Path("/v1/brokers")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Broker Resource", description = "Endpoints for managing brokers")
public interface BrokerResourceAPI {

    @Operation(summary = "Find broker by ID")
    @APIResponse(
            responseCode = "200",
            description = "Broker found",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = BrokerManagementResponse.class),
                    examples = @ExampleObject(
                            name = "Broker found",
                            value = """
                                    {
                                      "id": "d290f1ee-6c54-4b01-90e6-d701748f0851",
                                      "name": "Balanz",
                                      "canEdit": true,
                                      "canDelete": true
                                    }
                                    """
                    )
            )
    )
    @APIResponse(
            responseCode = "400",
            description = "Bad Request",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(implementation = ErrorResponse.class),
                    examples = @ExampleObject(
                            name = "Invalid UUID",
                            value = """
                                    {
                                      "type": "about:blank",
                                      "title": "Invalid data",
                                      "status": 400,
                                      "detail": "Validation failed for request body, request parameters or path variables",
                                      "errors": ["id must be a valid UUID"],
                                      "instance": "http://localhost:8055/v1/brokers/invalid-id"
                                    }
                                    """
                    )
            )
    )
    @APIResponse(
            responseCode = "404",
            description = "Broker not found",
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
                                      "instance": "http://localhost:8055/v1/brokers/d290f1ee-6c54-4b01-90e6-d701748f0851"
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
                                      "instance": "http://localhost:8055/v1/brokers/d290f1ee-6c54-4b01-90e6-d701748f0851"
                                    }
                                    """
                    )
            )
    )
    @GET
    @Path("/{id}")
    Response findById(
            @PathParam("id")
            @UUID(message = "id must be a valid UUID")
            @Parameter(
                    description = "UUID of the broker to retrieve",
                    example = "d290f1ee-6c54-4b01-90e6-d701748f0851",
                    required = true
            )
            String id
    );

    @Operation(summary = "Retrieve all brokers")
    @APIResponse(
            responseCode = "200",
            description = "Retrieve all brokers",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = BrokerManagementResponse[].class),
                    examples = @ExampleObject(
                            name = "Brokers list",
                            value = """
                                    [
                                      {
                                        "id": "d290f1ee-6c54-4b01-90e6-d701748f0851",
                                        "name": "Balanz",
                                        "canEdit": true,
                                        "canDelete": true
                                      },
                                      {
                                        "id": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                                        "name": "IOL",
                                        "canEdit": true,
                                        "canDelete": true
                                      }
                                    ]
                                    """
                    )
            )
    )
    @APIResponse(
            responseCode = "204",
            description = "No brokers found",
            content = @Content(mediaType = "application/json")
    )
    @GET
    Response findAll();

    @Operation(summary = "Save a broker")
    @RequestBody(
            description = "Broker payload to create",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = BrokerRequest.class),
                    examples = @ExampleObject(
                            name = "Save broker",
                            value = """
                                    {
                                      "name": "Balanz"
                                    }
                                    """
                    )
            )
    )
    @APIResponse(
            responseCode = "201",
            description = "Broker created successfully",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = BrokerManagementResponse.class),
                    examples = @ExampleObject(
                            name = "Broker created",
                            value = """
                                    {
                                      "id": "d290f1ee-6c54-4b01-90e6-d701748f0851",
                                      "name": "Balanz",
                                      "canEdit": true,
                                      "canDelete": true
                                    }
                                    """
                    )
            )
    )
    @APIResponse(
            responseCode = "400",
            description = "Invalid request — validation failed",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(implementation = ErrorResponse.class),
                    examples = @ExampleObject(
                            name = "Validation error",
                            value = """
                                    {
                                      "type": "about:blank",
                                      "title": "Invalid data",
                                      "status": 400,
                                      "detail": "Validation failed for request body, request parameters or path variables",
                                      "errors": ["Broker name must not be empty"],
                                      "instance": "http://localhost:8055/v1/brokers"
                                    }
                                    """
                    )
            )
    )
    @APIResponse(
            responseCode = "409",
            description = "Broker name already exists",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(implementation = ErrorResponse.class),
                    examples = @ExampleObject(
                            name = "Conflict",
                            value = """
                                    {
                                      "type": "about:blank",
                                      "title": "Conflict",
                                      "status": 409,
                                      "errors": ["Broker with name Balanz already exists"],
                                      "instance": "http://localhost:8055/v1/brokers"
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
                                      "instance": "http://localhost:8055/v1/brokers"
                                    }
                                    """
                    )
            )
    )
    @POST
    Response save(@Valid BrokerRequest brokerRequest);

    @Operation(summary = "Update a broker")
    @APIResponse(
            responseCode = "200",
            description = "Broker updated successfully",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = BrokerManagementResponse.class),
                    examples = @ExampleObject(
                            name = "Broker updated",
                            value = """
                                    {
                                      "id": "d290f1ee-6c54-4b01-90e6-d701748f0851",
                                      "name": "Balanz",
                                      "canEdit": true,
                                      "canDelete": true
                                    }
                                    """
                    )
            )
    )
    @APIResponse(
            responseCode = "400",
            description = "Invalid request — validation failed",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(implementation = ErrorResponse.class),
                    examples = @ExampleObject(
                            name = "Validation error",
                            value = """
                                    {
                                      "type": "about:blank",
                                      "title": "Invalid data",
                                      "status": 400,
                                      "detail": "Validation failed for request body, request parameters or path variables",
                                      "errors": ["id must be a valid UUID", "Broker name must be between 1 and 32 characters"],
                                      "instance": "http://localhost:8055/v1/brokers/d290f1ee-6c54-4b01-90e6-d701748f0851"
                                    }
                                    """
                    )
            )
    )
    @APIResponse(
            responseCode = "404",
            description = "Broker not found",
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
                                      "instance": "http://localhost:8055/v1/brokers/d290f1ee-6c54-4b01-90e6-d701748f0851"
                                    }
                                    """
                    )
            )
    )
    @APIResponse(
            responseCode = "409",
            description = "Conflict — broker name already exists, or broker has associated cedears",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(implementation = ErrorResponse.class),
                    examples = {
                            @ExampleObject(
                                    name = "Name already exists",
                                    value = """
                                            {
                                              "type": "about:blank",
                                              "title": "Conflict",
                                              "status": 409,
                                              "errors": ["Broker with name Balanz already exists"],
                                              "instance": "http://localhost:8055/v1/brokers/d290f1ee-6c54-4b01-90e6-d701748f0851"
                                            }
                                            """
                            ),
                            @ExampleObject(
                                    name = "Has associated cedears",
                                    value = """
                                            {
                                              "type": "about:blank",
                                              "title": "Conflict",
                                              "status": 409,
                                              "detail": "Broker has associated cedears",
                                              "errors": ["Cannot update broker"],
                                              "instance": "http://localhost:8055/v1/brokers/d290f1ee-6c54-4b01-90e6-d701748f0851"
                                            }
                                            """
                            )
                    }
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
                                      "instance": "http://localhost:8055/v1/brokers/d290f1ee-6c54-4b01-90e6-d701748f0851"
                                    }
                                    """
                    )
            )
    )
    @PUT
    @Path("/{id}")
    Response update(
            @PathParam("id")
            @UUID(message = "id must be a valid UUID")
            @Parameter(
                    description = "UUID of the broker to update",
                    example = "d290f1ee-6c54-4b01-90e6-d701748f0851",
                    required = true
            )
            String id,
            @Valid BrokerRequest brokerRequest
    );

    @Operation(summary = "Delete a broker by ID")
    @APIResponse(
            responseCode = "204",
            description = "Broker deleted successfully"
    )
    @APIResponse(
            responseCode = "400",
            description = "Bad Request",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(implementation = ErrorResponse.class),
                    examples = @ExampleObject(
                            name = "Invalid UUID",
                            value = """
                                    {
                                      "type": "about:blank",
                                      "title": "Invalid data",
                                      "status": 400,
                                      "detail": "Validation failed for request body, request parameters or path variables",
                                      "errors": ["id must be a valid UUID"],
                                      "instance": "http://localhost:8055/v1/brokers/invalid-id"
                                    }
                                    """
                    )
            )
    )
    @APIResponse(
            responseCode = "409",
            description = "Broker has associated cedears and cannot be deleted",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(implementation = ErrorResponse.class),
                    examples = @ExampleObject(
                            name = "Conflict",
                            value = """
                                    {
                                      "type": "about:blank",
                                      "title": "Conflict",
                                      "status": 409,
                                      "detail": "Broker has associated cedears",
                                      "errors": ["Cannot delete broker"],
                                      "instance": "http://localhost:8055/v1/brokers/d290f1ee-6c54-4b01-90e6-d701748f0851"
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
                                      "instance": "http://localhost:8055/v1/brokers/d290f1ee-6c54-4b01-90e6-d701748f0851"
                                    }
                                    """
                    )
            )
    )
    @DELETE
    @Path("/{id}")
    Response delete(
            @PathParam("id")
            @UUID(message = "id must be a valid UUID")
            @Parameter(
                    description = "UUID of the broker to delete",
                    example = "d290f1ee-6c54-4b01-90e6-d701748f0851",
                    required = true
            )
            String id
    );
}
