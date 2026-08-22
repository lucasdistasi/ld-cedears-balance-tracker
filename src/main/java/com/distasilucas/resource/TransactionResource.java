package com.distasilucas.resource;

import com.distasilucas.model.request.TransactionRequest;
import com.distasilucas.resource.api.TransactionResourceAPI;
import com.distasilucas.service.TransactionService;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class TransactionResource implements TransactionResourceAPI {

    private final TransactionService transactionService;

    @Override
    public Response saveTransaction(@Valid TransactionRequest transactionRequest) {
        log.debug("Request received for transaction: {}", transactionRequest);

        transactionService.execute(transactionRequest);

        return Response.status(Response.Status.CREATED)
                .build();
    }
}
