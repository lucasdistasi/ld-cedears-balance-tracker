package com.distasilucas.repository;

import com.distasilucas.entity.OutboxEntity;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;

import java.time.LocalDateTime;
import java.util.UUID;

@ApplicationScoped
public class OutboxEventRepository implements PanacheRepositoryBase<OutboxEntity, UUID> {

    public long deleteCreatedAtOrBefore(LocalDateTime cutoff) {
        return delete("createdAt <= ?1", cutoff);
    }
}
