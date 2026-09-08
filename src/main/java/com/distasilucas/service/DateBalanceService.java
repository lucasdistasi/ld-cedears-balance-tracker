package com.distasilucas.service;

import com.distasilucas.entity.DateBalanceEntity;
import com.distasilucas.exception.ApiException;
import com.distasilucas.model.event.CacheInvalidationTriggerEvent;
import com.distasilucas.repository.DateBalanceRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Slf4j
@ApplicationScoped
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class DateBalanceService {

    private final Clock clock;
    private final DateBalanceRepository dateBalanceRepository;
    private final Event<CacheInvalidationTriggerEvent> cacheInvalidationEvent;

    @Transactional
    public void upsert(BigDecimal arsTotalBalance, BigDecimal usdTotalBalance) {
        var now = LocalDate.now(clock);
        var dateBalanceEntity = new DateBalanceEntity(arsTotalBalance, usdTotalBalance, now);

        log.info("Saving/Updating DateBalanceEntity for date {}", now);

        dateBalanceRepository.saveOrUpdate(dateBalanceEntity);
        cacheInvalidationEvent.fire(CacheInvalidationTriggerEvent.dateBalanceUpdated());
    }

    public Optional<DateBalanceEntity> findByDate(LocalDate date) {
        log.debug("Searching Optional<DateBalanceEntity> for date {}", date);

        return dateBalanceRepository.find("date = ?1", date).firstResultOptional();
    }

    public List<DateBalanceEntity> findByDates(List<LocalDate> dates) {
        return dateBalanceRepository.findByDates(dates);
    }

    public List<DateBalanceEntity> findBetweenDates(LocalDate from, LocalDate to) {
        if (from.isAfter(to) || from.isEqual(to)) {
            throw new ApiException("The 'from' date must be before the 'to' date", Response.Status.BAD_REQUEST);
        }

        return dateBalanceRepository.findBetweenDates(from, to);
    }

    public Optional<LocalDate> findEarliestDate() {
        log.debug("Searching for earliest DateBalanceEntity date");

        return dateBalanceRepository.findEarliestDate();
    }

    public Optional<LocalDate> findLatestDate() {
        log.debug("Searching for latest DateBalanceEntity date");

        return dateBalanceRepository.findLatestDate();
    }
}
