package com.distasilucas.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "dates_balance")
@Getter
@Setter
@ToString
@NoArgsConstructor
public class DateBalanceEntity extends PanacheEntity {

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal balance;

    @Column(nullable = false, unique = true)
    private LocalDate date;

    public DateBalanceEntity(BigDecimal balance, LocalDate date) {
        this.balance = balance;
        this.date = date;
    }
}
