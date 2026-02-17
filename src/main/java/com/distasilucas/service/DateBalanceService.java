package com.distasilucas.service;

import com.distasilucas.entity.DateBalanceEntity;
import com.distasilucas.repository.DateBalanceRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Slf4j
@ApplicationScoped
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class DateBalanceService {

    private final DateBalanceRepository dateBalanceRepository;
    private final Clock clock;

    @Transactional
    public void upsert(BigDecimal arsTotalBalance, BigDecimal usdTotalBalance) {
        var now = LocalDate.now(clock);
        var dateBalanceEntity = new DateBalanceEntity(arsTotalBalance, usdTotalBalance, now);

        log.info("Saving/Updating DateBalanceEntity for date {}", now);

        dateBalanceRepository.saveOrUpdate(dateBalanceEntity);
    }

    public List<DateBalanceEntity> findByDates(List<LocalDate> dates) {
        return dateBalanceRepository.findByDates(dates);
    }

    public List<DateBalanceEntity> findBetweenDates(LocalDate from, LocalDate to) {
        return dateBalanceRepository.findBetweenDates(from, to);
    }
}
