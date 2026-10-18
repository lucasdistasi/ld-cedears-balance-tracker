package com.distasilucas.service;

import com.distasilucas.exception.ApiException;
import com.distasilucas.model.TransactionContext;
import com.distasilucas.model.event.CacheInvalidationTriggerEvent;
import com.distasilucas.model.external.CedearClientResponse;
import com.distasilucas.model.request.TransactionRequest;
import com.distasilucas.service.external.ArsDollarServiceClient;
import com.distasilucas.service.external.CedearsServiceClient;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.core.Response;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.math.BigDecimal;
import java.time.LocalDate;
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
    private final CedearsServiceClient cedearsServiceClient;
    private final ArsDollarServiceClient arsDollarServiceClient;
    private final OutboxPublisherService outboxPublisherService;
    private final Event<CacheInvalidationTriggerEvent> cacheInvalidationEvent;
    private final String transactionTopic;

    @Inject
    public TransactionService(CedearService cedearService,
                              BrokerService brokerService,
                              CedearsServiceClient cedearsServiceClient,
                              ArsDollarServiceClient arsDollarServiceClient,
                              OutboxPublisherService outboxPublisherService,
                              Event<CacheInvalidationTriggerEvent> cacheInvalidationEvent,
                              @ConfigProperty(name = "app.save-cedear-transaction") String transactionTopic
    ) {
        this.cedearService = cedearService;
        this.brokerService = brokerService;
        this.cedearsServiceClient = cedearsServiceClient;
        this.arsDollarServiceClient = arsDollarServiceClient;
        this.outboxPublisherService = outboxPublisherService;
        this.cacheInvalidationEvent = cacheInvalidationEvent;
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
            sellCedear(request);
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

        var triggerEvent = BUY.equals(request.type())
                ? CacheInvalidationTriggerEvent.cedearBought(ticker)
                : CacheInvalidationTriggerEvent.cedearSold(ticker);
        cacheInvalidationEvent.fire(triggerEvent);
    }

    private void sellCedear(TransactionRequest request) {
        var ticker = request.ticker();
        var brokerId = request.brokerId();
        var quantityToSell = request.quantity();
        var affected = cedearService.subtractQuantityIfEnough(ticker, quantityToSell, brokerId);

        if (affected == 0) {
            var exists = cedearService.findByTickerAndBrokerId(ticker, brokerId).isPresent();

            if (!exists) {
                throw new ApiException(
                        String.format(NO_CEDEAR_HOLDINGS, ticker),
                        Response.Status.NOT_FOUND
                );
            }

            throw new ApiException("Not enough balance", Response.Status.BAD_REQUEST);
        }

        var optionalCedear = cedearService.findByTickerAndBrokerId(ticker, brokerId);
        optionalCedear.ifPresent(holding -> {
            if (holding.getQuantity() == 0L) {
                cedearService.deleteById(holding.getId());
            }
        });
    }

    private void buyCedear(UUID brokerId, TransactionRequest transactionRequest) {
        cedearService.addQuantity(transactionRequest.ticker(), transactionRequest.quantity(), brokerId);
    }

    private CompletableFuture<CedearClientResponse> fetchCedearAsync(String ticker) {
        return CompletableFuture.supplyAsync(
                () -> cedearsServiceClient.findByTicker(ticker),
                ForkJoinPool.commonPool()
        );
    }

    private CompletableFuture<BigDecimal> fetchCclAsync(LocalDate date) {
        return CompletableFuture.supplyAsync(
                () -> arsDollarServiceClient.findCclMidPriceByDate(date),
                ForkJoinPool.commonPool()
        );
    }
}
