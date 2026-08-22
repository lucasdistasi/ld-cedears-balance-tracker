package com.distasilucas.service;

import com.distasilucas.constants.CacheEventConstants;
import com.distasilucas.entity.BrokerEntity;
import com.distasilucas.entity.CedearEntity;
import com.distasilucas.exception.ApiException;
import com.distasilucas.model.external.CedearClientResponse;
import com.distasilucas.model.request.TransactionRequest;
import com.distasilucas.service.external.CedearsServiceClient;
import com.distasilucas.model.TransactionContext;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.core.Response;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ForkJoinPool;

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
    public void execute(TransactionRequest request) {
        log.info("Transaction received: {}", request);
        var context = resolveTransactionContext(request);
        applyTransactionChanges(context);
        publishTransaction(context);
    }

    private TransactionContext resolveTransactionContext(TransactionRequest request) {
        var broker = brokerService.findById(request.brokerId());
        var ticker = request.ticker();
        var transactionDate = request.date().toLocalDate();

        CedearClientResponse cedear;
        BigDecimal ccl;
        try {
            cedear = fetchCedearAsync(ticker).join();
            ccl = fetchCclAsync(transactionDate).join();
        } catch (CompletionException ex) {
            Throwable cause = ex.getCause();

            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }

            throw new ApiException("Failed to resolve transaction data", Response.Status.BAD_GATEWAY, ex);
        }

        if (cedear == null) {
            throw new ApiException(String.format("Cedear '%s' not found", ticker), Response.Status.NOT_FOUND);
        }

        if (ccl == null || ccl.signum() <= 0) {
            throw new ApiException("CCL price not available for date " + transactionDate, Response.Status.BAD_GATEWAY);
        }

        return new TransactionContext(request, broker, cedear, ccl);
    }

    private void applyTransactionChanges(TransactionContext context) {
        var request = context.request();

        if (SELL.equals(request.type())) {
            var optionalCedearEntity = cedearService.findByTickerAndBrokerId(request.ticker(), request.brokerId());
            sellCedear(optionalCedearEntity, request);
            return;
        }

        if (BUY.equals(request.type())) {
            buyCedear(request.brokerId(), request);
        }
    }

    private void publishTransaction(TransactionContext context) {
        var request = context.request();
        var broker = context.broker();
        var ccl = context.ccl();
        var ticker = request.ticker();
        var aggregateId = ticker + "_" + broker.getId();

        var transactionEvent = request.toTransactionEvent(broker.getName(), ccl);

        outboxPublisherService.publishOutboxEvent(aggregateId, transactionTopic, transactionEvent);
        cacheService.invalidateInsightsCachesOnTransaction(ticker);

        var invalidationEventType = BUY.equals(request.type())
                ? CacheEventConstants.CEDEAR_BOUGHT_EVENT
                : CacheEventConstants.CEDEAR_SOLD_EVENT;
        cacheInvalidationEventPublisher.fire(invalidationEventType);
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
        cedearService.addQuantity(transactionRequest.ticker(), transactionRequest.quantity(), brokerId);
    }

    private boolean hasEnoughBalance(Long quantityOwned, Long quantityToSell) {
        return quantityOwned >= quantityToSell;
    }

    private boolean isSellingAll(Long quantityOwned, Long quantityToSell) {
        return quantityOwned.equals(quantityToSell);
    }

    private CompletableFuture<CedearClientResponse> fetchCedearAsync(String ticker) {
        return CompletableFuture.supplyAsync(
                () -> cedearsServiceClient.findByTicker(ticker),
                ForkJoinPool.commonPool()
        );
    }

    private CompletableFuture<BigDecimal> fetchCclAsync(LocalDate date) {
        return CompletableFuture.supplyAsync(
                () -> cedearsServiceClient.findCclMidPriceByDate(date),
                ForkJoinPool.commonPool()
        );
    }
}
