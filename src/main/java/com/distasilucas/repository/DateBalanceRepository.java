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

    public void saveOrUpdate(DateBalanceEntity entity) {
        var optionalDateBalance = find("date", entity.getDate()).firstResultOptional();

        if (optionalDateBalance.isPresent()) {
            var dateBalance = optionalDateBalance.get();
            entity.setId(dateBalance.getId());
            getEntityManager().merge(entity);

            log.debug("Updated DateBalanceEntity. Before {} | After {}", dateBalance, entity);
        } else {
            persist(entity);

            log.debug("Saved DateBalanceEntity {}", entity);
        }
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
