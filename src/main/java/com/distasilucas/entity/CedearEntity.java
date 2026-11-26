package com.distasilucas.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.DynamicUpdate;

import java.util.Locale;
import java.util.UUID;

@Entity
@Table(
        name = "cedears",
        indexes = @Index(
                name = "idx_cedears_broker_id",
                columnList = "broker_id"
        ),
        uniqueConstraints = @UniqueConstraint(
                name = "uq_cedears_ticker_broker",
                columnNames = {"ticker", "broker_id"}
        )
)
@Getter
@Setter
@ToString
@DynamicUpdate
@NoArgsConstructor
@AllArgsConstructor
public class CedearEntity extends PanacheEntityBase {

    @Id
    private UUID id = UUID.randomUUID();

    @Column(length = 12, nullable = false)
    private String ticker;

    @Column(nullable = false)
    private Long quantity;

    @ToString.Exclude
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "broker_id", nullable = false)
    private BrokerEntity broker;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    public CedearEntity(String ticker, Long quantity, BrokerEntity broker) {
        this.ticker = ticker;
        this.quantity = quantity;
        this.broker = broker;
    }

    public CedearEntity(UUID id, String ticker, Long quantity, BrokerEntity broker) {
        this.id = id;
        this.ticker = ticker;
        this.quantity = quantity;
        this.broker = broker;
    }

    @PrePersist
    @PreUpdate
    void normalizeTicker() {
        if (ticker != null) {
            ticker = ticker.toUpperCase(Locale.ROOT);
        }
    }
}
