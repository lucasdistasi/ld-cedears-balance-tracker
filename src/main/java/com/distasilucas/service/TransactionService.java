package com.distasilucas.service;

import com.distasilucas.exception.ApiException;
import com.distasilucas.model.TransactionContext;
import com.distasilucas.model.event.CacheInvalidationTriggerEvent;
import com.distasilucas.model.external.CedearClientResponse;
import com.distasilucas.model.request.TransactionRequest;
import com.distasilucas.repository.CedearTransactionIdempotencyRepository;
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
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ForkJoinPool;

import static com.distasilucas.constants.Constants.IDEMPOTENCY_KEY_HEADER;
import static com.distasilucas.constants.Constants.NO_CEDEAR_HOLDINGS;
import static com.distasilucas.model.TransactionType.BUY;
import static com.distasilucas.model.TransactionType.SELL;

@Slf4j
@ApplicationScoped
public class TransactionService {

    private final CedearService cedearService;
    private final BrokerService brokerService;
    private final CedearTransactionIdempotencyRepository idempotencyRepository;
    private final CedearsServiceClient cedearsServiceClient;
    private final ArsDollarServiceClient arsDollarServiceClient;
    private final OutboxPublisherService outboxPublisherService;
    private final Event<CacheInvalidationTriggerEvent> cacheInvalidationEvent;
    private final String transactionTopic;

    @Inject
    public TransactionService(CedearService cedearService,
                              BrokerService brokerService,
                              CedearTransactionIdempotencyRepository idempotencyRepository,
                              CedearsServiceClient cedearsServiceClient,
                              ArsDollarServiceClient arsDollarServiceClient,
                              OutboxPublisherService outboxPublisherService,
                              Event<CacheInvalidationTriggerEvent> cacheInvalidationEvent,
                              @ConfigProperty(name = "app.save-cedear-transaction") String transactionTopic
    ) {
        this.cedearService = cedearService;
        this.brokerService = brokerService;
        this.idempotencyRepository = idempotencyRepository;
        this.cedearsServiceClient = cedearsServiceClient;
        this.arsDollarServiceClient = arsDollarServiceClient;
        this.outboxPublisherService = outboxPublisherService;
        this.cacheInvalidationEvent = cacheInvalidationEvent;
        this.transactionTopic = transactionTopic;
    }

    @Transactional
    public void execute(String idempotencyKey, TransactionRequest request) {
        if (isIdempotentRetry(idempotencyKey, request)) {
            log.debug("Ignoring retry for transaction with idempotency key {}", idempotencyKey);
            return;
        }

        log.info("Transaction received: {}", request);
        var context = resolveTransactionContext(idempotencyKey, request);
        applyTransactionChanges(context);
        publishTransaction(context);
    }

    private TransactionContext resolveTransactionContext(String idempotencyKey, TransactionRequest request) {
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

        return new TransactionContext(idempotencyKey, request, broker, cedear, ccl);
    }

    private boolean isIdempotentRetry(String idempotencyKey, TransactionRequest request) {
        var requestFingerprint = requestFingerprint(request);
        var inserted = idempotencyRepository.insertIfAbsent(idempotencyKey, requestFingerprint);
        if (inserted != 0) return false;

        var existing = idempotencyRepository.findById(idempotencyKey);
        if (existing == null) {
            var message = IDEMPOTENCY_KEY_HEADER + " is already being processed";
            throw new ApiException(message, Response.Status.CONFLICT);
        }

        if (!existing.getRequestFingerprint().equals(requestFingerprint)) {
            var message = IDEMPOTENCY_KEY_HEADER + " was already used for a different transaction";
            throw new ApiException(message, Response.Status.CONFLICT);
        }

        return true;
    }

    private String requestFingerprint(TransactionRequest request) {
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            updateNullable(digest, request.ticker());
            updateNullable(digest, request.quantity() == null ? null : request.quantity().toString());
            updateNullable(digest, request.type() == null ? null : request.type().name());
            updateNullable(digest, canonicalDecimal(request.subtotal()));
            updateNullable(digest, request.brokerId() == null ? null : request.brokerId().toString());
            updateNullable(digest, request.date() == null ? null : request.date().toString());
            updateTaxes(digest, request.taxes());

            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }

    private void updateTaxes(MessageDigest digest, Map<String, BigDecimal> taxes) {
        if (taxes == null) {
            digest.update((byte) 0);
            return;
        }

        digest.update((byte) 1);
        digest.update(ByteBuffer.allocate(Integer.BYTES).putInt(taxes.size()).array());

        var entries = new ArrayList<>(taxes.entrySet());
        entries.sort(Map.Entry.comparingByKey(Comparator.nullsFirst(Comparator.naturalOrder())));
        entries.forEach(entry -> {
            updateNullable(digest, entry.getKey());
            updateNullable(digest, canonicalDecimal(entry.getValue()));
        });
    }

    private void updateNullable(MessageDigest digest, String value) {
        if (value == null) {
            digest.update((byte) 0);
            return;
        }

        var bytes = value.getBytes(StandardCharsets.UTF_8);
        digest.update((byte) 1);
        digest.update(ByteBuffer.allocate(Integer.BYTES).putInt(bytes.length).array());
        digest.update(bytes);
    }

    private String canonicalDecimal(BigDecimal value) {
        return value == null ? null : value.stripTrailingZeros().toPlainString();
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

        var transactionEvent = request.toTransactionEvent(context.idempotencyKey(), broker.getName(), ccl);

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
