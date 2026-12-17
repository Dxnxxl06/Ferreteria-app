package com.bkseducate.domain.model;

import java.math.BigDecimal;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "tools")
@Getter
@Setter
@NoArgsConstructor
public class Tool {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false)
    private String name;

    private String type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ToolStatus status = ToolStatus.AVAILABLE;

    @Column(length = 500)
    private String description;

    private String providerId;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal pricePerDay;

    /** Bloqueo optimista: evita que dos clientes alquilen la misma herramienta a la vez. */
    @Version
    private Long version;
}
