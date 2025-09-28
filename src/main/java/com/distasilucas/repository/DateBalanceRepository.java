package com.distasilucas.repository;

import com.distasilucas.entity.DateBalanceEntity;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@ApplicationScoped
public class DateBalanceRepository implements PanacheRepositoryBase<DateBalanceEntity, UUID> {

    public Optional<DateBalanceEntity> findByDate(LocalDate date) {
        log.info("Searching Optional<DateBalanceEntity> in database by date {}", date);

        return find("date", date).firstResultOptional();
    }

    public List<DateBalanceEntity> findByDates(List<LocalDate> dates) {
        log.info("Searching List<DateBalanceEntity> in database by dates {}", dates);

        return list("date in ?1", dates);
    }

    public List<DateBalanceEntity> findBetweenDates(LocalDate from, LocalDate to) {
        log.info("Searching List<DateBalanceEntity> in database by date from {} to {}", from, to);

        return list("date >= ?1 and date <= ?2", from, to);
    }
}
