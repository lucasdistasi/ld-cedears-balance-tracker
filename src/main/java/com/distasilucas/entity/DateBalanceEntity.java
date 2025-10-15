package com.distasilucas.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "dates_balance")
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class DateBalanceEntity extends PanacheEntityBase {

    @Id
    private UUID id = UUID.randomUUID();

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal balance;

    @Column(name = "usd_balance", nullable = false, precision = 19, scale = 4)
    private BigDecimal usdBalance;

    @Column(nullable = false, unique = true)
    private LocalDate date;

    public DateBalanceEntity(BigDecimal balance, BigDecimal usdBalance, LocalDate date) {
        this.balance = balance;
        this.usdBalance = usdBalance;
        this.date = date;
    }
}
