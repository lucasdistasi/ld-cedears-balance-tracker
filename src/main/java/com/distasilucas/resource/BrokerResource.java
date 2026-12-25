package com.distasilucas.resource;

import com.distasilucas.entity.BrokerEntity;
import com.distasilucas.model.request.BrokerRequest;
import com.distasilucas.model.response.BrokerManagementResponse;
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
        var brokerId = java.util.UUID.fromString(id);
        var brokerEntity = brokerService.findById(brokerId);
        var hasAssociatedCedears = brokerService.hasAssociatedCedearsForRead(brokerId);
        var response = toResponse(brokerEntity, !hasAssociatedCedears);

        return Response.ok(response).build();
    }

    @Override
    public Response findAll() {
        var brokers = brokerService.findAll();

        if (brokers.isEmpty()) {
            return Response.noContent().build();
        }

        var brokerIds = brokers.stream()
                .map(BrokerEntity::getId)
                .toList();
        var brokerIdsWithAssociatedCedears = brokerService.findBrokerIdsWithAssociatedCedears(brokerIds);
        var response = brokers.stream()
                .map(broker -> toResponse(broker, !brokerIdsWithAssociatedCedears.contains(broker.getId())))
                .toList();

        return Response.ok(response).build();
    }

    @Override
    public Response save(@Valid BrokerRequest brokerRequest) {
        var brokerEntity = brokerService.save(brokerRequest);
        var response = toResponse(brokerEntity, !brokerService.hasAssociatedCedearsForRead(brokerEntity.getId()));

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
        var brokerEntity = brokerService.update(java.util.UUID.fromString(id), brokerRequest);
        var response = toResponse(brokerEntity, !brokerService.hasAssociatedCedearsForRead(brokerEntity.getId()));

        return Response.ok(response).build();
    }

    @Override
    public Response delete(@PathParam("id") @UUID(message = "id must be a valid UUID") String id) {
        brokerService.deleteById(java.util.UUID.fromString(id));

        return Response.noContent().build();
    }

    private BrokerManagementResponse toResponse(BrokerEntity broker, boolean canEditAndDelete) {
        return new BrokerManagementResponse(
                broker.getId(),
                broker.getName().toUpperCase(Locale.ROOT),
                canEditAndDelete,
                canEditAndDelete
        );
    }
}
