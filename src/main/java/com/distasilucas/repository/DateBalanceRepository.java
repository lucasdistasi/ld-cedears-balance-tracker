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

    /**
     * Atomically inserts a {@code dates_balance} row for the entity's date, or updates the
     * existing one via PostgreSQL's {@code ON CONFLICT (date) DO UPDATE}. Safe under concurrent
     * writes for the same date.
     * <p>
     * This write is issued as native SQL, so it bypasses the Hibernate first-level cache
     * (persistence context). Any {@code DateBalanceEntity} already loaded in the same transaction
     * or session is NOT refreshed by this upsert, and a subsequent read may return that stale
     * in-memory instance. Do not read back the row after this call, nor mutate and flush an
     * already-loaded entity in the same transaction, if you expect to see these new values.
     */
    public void saveOrUpdate(DateBalanceEntity entity) {
        var query = """
                INSERT INTO dates_balance (id, balance, usd_balance, date)
                VALUES (:id, :balance, :usdBalance, :date)
                ON CONFLICT (date) DO UPDATE
                SET balance = EXCLUDED.balance,
                    usd_balance = EXCLUDED.usd_balance
                """;

        getEntityManager()
                .createNativeQuery(query)
                .setParameter("id", entity.getId())
                .setParameter("balance", entity.getBalance())
                .setParameter("usdBalance", entity.getUsdBalance())
                .setParameter("date", entity.getDate())
                .executeUpdate();

        log.debug("Upserted DateBalanceEntity {}", entity);
    }

    public List<DateBalanceEntity> findByDates(List<LocalDate> dates) {
        log.debug("Searching List<DateBalanceEntity> in database by dates {}", dates);

        return list("date in ?1 order by date asc", dates);
    }

    public List<DateBalanceEntity> findBetweenDates(LocalDate from, LocalDate to) {
        log.debug("Searching List<DateBalanceEntity> in database by date from {} to {}", from, to);

        return list("date >= ?1 and date <= ?2 order by date asc", from, to);
    }

    public Optional<LocalDate> findEarliestDate() {
        LocalDate result = getEntityManager()
                .createQuery("SELECT MIN(d.date) FROM DateBalanceEntity d", LocalDate.class)
                .getSingleResult();

        return Optional.ofNullable(result);
    }

    public Optional<LocalDate> findLatestDate() {
        LocalDate result = getEntityManager()
                .createQuery("SELECT MAX(d.date) FROM DateBalanceEntity d", LocalDate.class)
                .getSingleResult();

        return Optional.ofNullable(result);
    }
}
