package com.distasilucas.entity;

import com.distasilucas.model.response.BrokerResponse;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "brokers")
@Getter
@Setter
@ToString
@NoArgsConstructor
public class BrokerEntity extends PanacheEntityBase {

    @Id
    private UUID id = UUID.randomUUID();

    @Column(nullable = false, unique = true, length = 32)
    private String name;

    @JsonIgnore
    @ToString.Exclude
    @OneToMany(mappedBy = "broker", cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    private List<CedearEntity> cedears = new ArrayList<>();

    public BrokerEntity(UUID id, String name) {
        this.id = id;
        this.name = name;
    }

    public BrokerEntity(String name) {
        this.name = name;
    }

    public BrokerResponse toResponse() {
        return new BrokerResponse(this.id, this.name.toUpperCase());
    }
}
