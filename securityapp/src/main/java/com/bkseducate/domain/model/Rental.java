package com.bkseducate.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "rentals")
@Getter
@Setter
@NoArgsConstructor
public class Rental {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Tool tool;

    @Column(nullable = false)
    private LocalDate rentalDate;

    /** Fecha pactada de devolución. */
    @Column(nullable = false)
    private LocalDate returnDate;

    /** Fecha real de devolución; null mientras el alquiler siga activo. */
    private LocalDate actualReturnDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RentalStatus rentalStatus = RentalStatus.ACTIVE;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount;

    @OneToMany(mappedBy = "rental")
    private List<Payment> payments = new ArrayList<>();

    @OneToMany(mappedBy = "rental")
    private List<DamageReport> damages = new ArrayList<>();
}
