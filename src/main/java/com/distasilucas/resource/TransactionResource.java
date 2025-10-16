package com.distasilucas.resource;

import com.distasilucas.model.request.TransactionRequest;
import com.distasilucas.service.TransactionService;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
@Path("/api/v1/transactions")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class TransactionResource {

    private final TransactionService transactionService;

    @POST
    public Response saveTransaction(@Valid TransactionRequest transactionRequest) {
        log.info("Request received for transaction: {}", transactionRequest);

        transactionService.execute(transactionRequest);

        return Response.status(Response.Status.CREATED)
                .build();
    }
}
