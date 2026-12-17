package com.bkseducate.domain.model;

import java.math.BigDecimal;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "damage_reports")
@Getter
@Setter
@NoArgsConstructor
public class DamageReport {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Rental rental;

    @Column(nullable = false, length = 500)
    private String damageDescription;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal damageCost;
}
