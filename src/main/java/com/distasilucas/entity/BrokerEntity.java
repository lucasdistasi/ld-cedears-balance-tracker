package com.distasilucas.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "brokers")
@Getter
@Setter
@ToString
@NoArgsConstructor
public class BrokerEntity extends PanacheEntity {

    @Column(nullable = false)
    private String name;

    @ToString.Exclude
    @OneToMany(mappedBy = "broker", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CedearEntity> cedears = new ArrayList<>();

    public BrokerEntity(String name) {
        this.name = name.toUpperCase();
    }
}
