package com.distasilucas.service;

import com.distasilucas.constants.CacheEventConstants;
import com.distasilucas.entity.CedearEntity;
import com.distasilucas.exception.ApiException;
import com.distasilucas.model.request.TransactionRequest;
import com.distasilucas.service.external.CedearsServiceClient;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.core.Response;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.Optional;
import java.util.UUID;

import static com.distasilucas.constants.Constants.NO_CEDEAR_HOLDINGS;
import static com.distasilucas.model.TransactionType.BUY;
import static com.distasilucas.model.TransactionType.SELL;

@Slf4j
@ApplicationScoped
public class TransactionService {

    private final CedearService cedearService;
    private final BrokerService brokerService;
    private final CacheService cacheService;
    private final CedearsServiceClient cedearsServiceClient;
    private final OutboxPublisherService outboxPublisherService;
    private final CacheInvalidationEventPublisher cacheInvalidationEventPublisher;
    private final String transactionTopic;

    @Inject
    public TransactionService(CedearService cedearService,
                              BrokerService brokerService,
                              CacheService cacheService,
                              CedearsServiceClient cedearsServiceClient,
                              OutboxPublisherService outboxPublisherService,
                              CacheInvalidationEventPublisher cacheInvalidationEventPublisher,
                              @ConfigProperty(name = "app.save-cedear-transaction") String transactionTopic
    ) {
        this.cedearService = cedearService;
        this.brokerService = brokerService;
        this.cacheService = cacheService;
        this.cedearsServiceClient = cedearsServiceClient;
        this.outboxPublisherService = outboxPublisherService;
        this.cacheInvalidationEventPublisher = cacheInvalidationEventPublisher;
        this.transactionTopic = transactionTopic;
    }

    @Transactional
    public void execute(TransactionRequest transactionRequest) {
        log.info("Transaction received: {}", transactionRequest);

        var brokerId = transactionRequest.brokerId();
        var brokerEntity = brokerService.findById(brokerId);

        if (SELL.equals(transactionRequest.type())) {
            var optionalCedearEntity = cedearService.findByTickerAndBrokerId(transactionRequest.ticker(), brokerId);
            sellCedear(optionalCedearEntity, transactionRequest);
        }

        if (BUY.equals(transactionRequest.type())) {
            buyCedear(brokerId, transactionRequest);
        }

        var transactionEvent = transactionRequest.toTransactionEvent(brokerEntity.getName());
        var aggregateId = transactionRequest.ticker() + "_" + brokerEntity.getId();

        outboxPublisherService.publishOutboxEvent(aggregateId, transactionTopic, transactionEvent);
        cacheService.invalidateInsightsCachesOnTransaction(transactionRequest.ticker());

        var invalidationEventType = BUY.equals(transactionRequest.type())
                ? CacheEventConstants.CEDEAR_BOUGHT_EVENT
                : CacheEventConstants.CEDEAR_SOLD_EVENT;
        cacheInvalidationEventPublisher.fire(
                CacheEventConstants.CEDEAR_AGGREGATE,
                aggregateId,
                invalidationEventType
        );
    }

    private void sellCedear(Optional<CedearEntity> optionalCedearEntity, TransactionRequest transactionRequest) {
        if (optionalCedearEntity.isEmpty()) {
            var message = String.format(NO_CEDEAR_HOLDINGS, transactionRequest.ticker());
            throw new ApiException(message, Response.Status.NOT_FOUND);
        }

        CedearEntity cedearEntity = optionalCedearEntity.get();
        var quantityOwned = cedearEntity.getQuantity();
        var quantityToSell = transactionRequest.quantity();

        if (!hasEnoughBalance(quantityOwned, quantityToSell)) {
            throw new ApiException("Not enough balance", Response.Status.BAD_REQUEST);
        }

        if (isSellingAll(quantityOwned, quantityToSell)) {
            cedearService.deleteById(cedearEntity.getId());
        } else {
            var remainingQuantity = quantityOwned - quantityToSell;
            cedearEntity.setQuantity(remainingQuantity);
        }
    }

    private void buyCedear(UUID brokerId, TransactionRequest transactionRequest) {
        // TODO - perhaps retrieve all and validate ticker exists
        cedearsServiceClient.findByTicker(transactionRequest.ticker());
        cedearService.addQuantity(transactionRequest.ticker(), transactionRequest.quantity(), brokerId);
    }

    private boolean hasEnoughBalance(Long quantityOwned, Long quantityToSell) {
        return quantityOwned >= quantityToSell;
    }

    private boolean isSellingAll(Long quantityOwned, Long quantityToSell) {
        return quantityOwned.equals(quantityToSell);
    }
}
