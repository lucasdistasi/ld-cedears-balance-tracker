package com.distasilucas.resource;

import com.distasilucas.entity.BrokerEntity;
import com.distasilucas.model.request.BrokerRequest;
import com.distasilucas.resource.api.BrokerResourceAPI;
import com.distasilucas.service.BrokerService;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.validator.constraints.UUID;

@Slf4j
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class BrokerResource implements BrokerResourceAPI {

    private final BrokerService brokerService;

    @Override
    public Response findById(@PathParam("id") @UUID(message = "id must be a valid UUID") String id) {
        var brokerEntity = brokerService.findById(java.util.UUID.fromString(id));
        var response = brokerEntity.toResponse();

        return Response.ok(response).build();
    }

    @Override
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
    public Response update(
            @PathParam("id")
            @UUID(message = "id must be a valid UUID")
            String id,

            @Valid
            BrokerRequest brokerRequest) {
        var brokerEntity = brokerService.update(java.util.UUID.fromString(id), brokerRequest);
        var response = brokerEntity.toResponse();

        return Response.ok(response).build();
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") @UUID(message = "id must be a valid UUID") String id) {
        brokerService.deleteById(java.util.UUID.fromString(id));

        return Response.noContent().build();
    }
}
