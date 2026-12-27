package com.distasilucas.resource;

import com.distasilucas.model.BrokerManagement;
import com.distasilucas.model.request.BrokerRequest;
import com.distasilucas.model.response.BrokerResponse;
import com.distasilucas.resource.api.BrokerResourceAPI;
import com.distasilucas.service.BrokerService;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import org.hibernate.validator.constraints.UUID;

import java.util.Locale;

@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class BrokerResource implements BrokerResourceAPI {

    private final BrokerService brokerService;

    @Override
    public Response findById(@PathParam("id") @UUID(message = "id must be a valid UUID") String id) {
        var management = brokerService.findByIdForManagement(java.util.UUID.fromString(id));
        var response = toResponse(management);

        return Response.ok(response).build();
    }

    @Override
    public Response findAll() {
        var brokers = brokerService.findAllForManagement();

        if (brokers.isEmpty()) {
            return Response.noContent().build();
        }

        var response = brokers.stream()
                .map(this::toResponse)
                .toList();

        return Response.ok(response).build();
    }

    @Override
    public Response save(@Valid BrokerRequest brokerRequest) {
        var management = brokerService.save(brokerRequest.name());
        var response = toResponse(management);

        return Response.status(Response.Status.CREATED)
                .entity(response)
                .build();
    }

    @Override
    public Response update(
            @PathParam("id")
            @UUID(message = "id must be a valid UUID")
            String id,

            @Valid
            BrokerRequest brokerRequest) {
        var management = brokerService.update(java.util.UUID.fromString(id), brokerRequest.name());
        var response = toResponse(management);

        return Response.ok(response).build();
    }

    @Override
    public Response delete(@PathParam("id") @UUID(message = "id must be a valid UUID") String id) {
        brokerService.deleteById(java.util.UUID.fromString(id));

        return Response.noContent().build();
    }

    private BrokerResponse toResponse(BrokerManagement management) {
        return new BrokerResponse(
                management.broker().id(),
                management.broker().name().toUpperCase(Locale.ROOT),
                management.canEdit(),
                management.canDelete()
        );
    }
}
