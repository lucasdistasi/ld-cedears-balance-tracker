package com.distasilucas.client;

import com.distasilucas.model.external.Cedear;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.QueryParam;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

import java.util.Collection;
import java.util.List;

@Path("/api/v1/cedears")
@RegisterRestClient(configKey = "cedears-service-client")
public interface CedearsServiceApiClient {

    @GET
    @Path("/{id}")
    Cedear findById(@PathParam("id") String id);

    @GET
    List<Cedear> findAll(@QueryParam("ids") Collection<String> ids);
}
