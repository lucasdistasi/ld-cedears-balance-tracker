package com.distasilucas.resource;

import com.distasilucas.entity.BrokerEntity;
import com.distasilucas.model.request.BrokerRequest;
import com.distasilucas.service.BrokerService;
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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.UUID;

@Slf4j
@RequiredArgsConstructor
@Path("/api/v1/brokers")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class BrokerResource {

    private final BrokerService brokerService;

    @GET
    @Path("/{id}")
    public Response findById(@PathParam("id") UUID id) {
        var brokerEntity = brokerService.findById(id);
        var response = brokerEntity.toResponse();

        return Response.ok(response).build();
    }

    @GET
    public Response findAll() {
        var response = brokerService.findAll()
                .stream()
                .map(BrokerEntity::toResponse)
                .toList();

        if (response.isEmpty()) {
            return Response.noContent().build();
        }

        return Response.ok(response).build();
    }

    @POST
    public Response save(@Valid BrokerRequest brokerRequest) {
        var brokerEntity = brokerService.save(brokerRequest);
        var response = brokerEntity.toResponse();

        return Response.status(Response.Status.CREATED)
                .entity(response)
                .build();
    }

    @PUT
    @Path("/{id}")
    public Response update(@PathParam("id") UUID id, @Valid BrokerRequest brokerRequest) {
        var brokerEntity = brokerService.update(id, brokerRequest);
        var response = brokerEntity.toResponse();

        return Response.ok(response).build();
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") UUID id) {
        brokerService.deleteById(id);

        return Response.noContent().build();
    }
}
