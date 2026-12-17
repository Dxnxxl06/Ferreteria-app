package com.bkseducate.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bkseducate.domain.model.DamageReport;
import com.bkseducate.domain.model.Payment;
import com.bkseducate.domain.model.Rental;
import com.bkseducate.domain.model.RentalStatus;
import com.bkseducate.domain.model.Role;
import com.bkseducate.domain.model.Tool;
import com.bkseducate.domain.model.ToolStatus;
import com.bkseducate.domain.model.User;
import com.bkseducate.domain.repository.DamageReportRepository;
import com.bkseducate.domain.repository.PaymentRepository;
import com.bkseducate.domain.repository.RentalRepository;
import com.bkseducate.domain.repository.ToolRepository;
import com.bkseducate.domain.repository.UserRepository;
import com.bkseducate.service.Errors.BusinessException;
import com.bkseducate.service.Errors.ForbiddenException;
import com.bkseducate.service.Errors.NotFoundException;
import com.bkseducate.web.dto.Dtos.DamageRequest;
import com.bkseducate.web.dto.Dtos.DamageResponse;
import com.bkseducate.web.dto.Dtos.PaymentRequest;
import com.bkseducate.web.dto.Dtos.PaymentResponse;
import com.bkseducate.web.dto.Dtos.RentalRequest;
import com.bkseducate.web.dto.Dtos.RentalResponse;

/**
 * Reglas del alquiler:
 * <ul>
 *   <li>Solo se alquila una herramienta AVAILABLE; el total es precio/día × días (mínimo 1).</li>
 *   <li>Al devolver, cada día de retraso suma un día más de tarifa.</li>
 *   <li>Un reporte de daño suma su costo al saldo y deja la herramienta en MAINTENANCE.</li>
 *   <li>No se aceptan pagos por encima del saldo pendiente.</li>
 * </ul>
 */
@Service
public class RentalService {

    private final RentalRepository rentals;
    private final ToolRepository tools;
    private final UserRepository users;
    private final PaymentRepository payments;
    private final DamageReportRepository damages;

    public RentalService(RentalRepository rentals, ToolRepository tools, UserRepository users,
            PaymentRepository payments, DamageReportRepository damages) {
        this.rentals = rentals;
        this.tools = tools;
        this.users = users;
        this.payments = payments;
        this.damages = damages;
    }

    @Transactional
    public RentalResponse rent(String email, RentalRequest req) {
        User user = currentUser(email);
        Tool tool = tools.findById(req.toolId())
                .orElseThrow(() -> new NotFoundException("Herramienta no encontrada: " + req.toolId()));
        if (tool.getStatus() != ToolStatus.AVAILABLE) {
            throw new BusinessException("La herramienta no está disponible (estado: " + tool.getStatus() + ")");
        }
        LocalDate today = LocalDate.now();
        if (!req.returnDate().isAfter(today)) {
            throw new BusinessException("La fecha de devolución debe ser posterior a hoy");
        }

        long days = ChronoUnit.DAYS.between(today, req.returnDate());
        Rental rental = new Rental();
        rental.setUser(user);
        rental.setTool(tool);
        rental.setRentalDate(today);
        rental.setReturnDate(req.returnDate());
        rental.setTotalAmount(tool.getPricePerDay().multiply(BigDecimal.valueOf(days)));
        tool.setStatus(ToolStatus.RENTED);
        tools.save(tool);
        return toResponse(rentals.save(rental));
    }

    @Transactional(readOnly = true)
    public List<RentalResponse> list(String email) {
        User user = currentUser(email);
        List<Rental> found = user.getRole() == Role.ADMIN ? rentals.findAll() : rentals.findByUserId(user.getId());
        return found.stream().map(RentalService::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public RentalResponse get(String email, String id) {
        return toResponse(findAuthorized(email, id));
    }

    @Transactional
    public RentalResponse giveBack(String id) {
        Rental rental = find(id);
        if (rental.getRentalStatus() == RentalStatus.RETURNED) {
            throw new BusinessException("El alquiler ya fue devuelto");
        }
        LocalDate today = LocalDate.now();
        long lateDays = ChronoUnit.DAYS.between(rental.getReturnDate(), today);
        Tool tool = rental.getTool();
        if (lateDays > 0) {
            rental.setTotalAmount(rental.getTotalAmount().add(tool.getPricePerDay().multiply(BigDecimal.valueOf(lateDays))));
        }
        rental.setActualReturnDate(today);
        rental.setRentalStatus(RentalStatus.RETURNED);
        if (tool.getStatus() == ToolStatus.RENTED) {
            tool.setStatus(ToolStatus.AVAILABLE);
            tools.save(tool);
        }
        return toResponse(rentals.save(rental));
    }

    @Transactional
    public PaymentResponse pay(String email, String rentalId, PaymentRequest req) {
        Rental rental = findAuthorized(email, rentalId);
        BigDecimal balance = balance(rental);
        if (req.amount().compareTo(balance) > 0) {
            throw new BusinessException("El pago excede el saldo pendiente (" + balance + ")");
        }
        Payment payment = new Payment();
        payment.setRental(rental);
        payment.setPaymentDate(LocalDate.now());
        payment.setPaymentMethod(req.method());
        payment.setTotalAmount(req.amount());
        Payment saved = payments.save(payment);
        return new PaymentResponse(saved.getId(), rentalId, saved.getPaymentDate(), saved.getPaymentMethod(),
                saved.getTotalAmount());
    }

    @Transactional
    public DamageResponse reportDamage(String rentalId, DamageRequest req) {
        Rental rental = find(rentalId);
        DamageReport report = new DamageReport();
        report.setRental(rental);
        report.setDamageDescription(req.description());
        report.setDamageCost(req.cost());
        DamageReport saved = damages.save(report);

        Tool tool = rental.getTool();
        tool.setStatus(ToolStatus.MAINTENANCE);
        tools.save(tool);
        return new DamageResponse(saved.getId(), rentalId, saved.getDamageDescription(), saved.getDamageCost());
    }

    // ---------- helpers ----------

    private User currentUser(String email) {
        return users.findByEmail(email).orElseThrow(() -> new NotFoundException("Usuario no encontrado"));
    }

    private Rental find(String id) {
        return rentals.findById(id).orElseThrow(() -> new NotFoundException("Alquiler no encontrado: " + id));
    }

    /** Un cliente solo ve y paga sus propios alquileres; el administrador, todos. */
    private Rental findAuthorized(String email, String id) {
        Rental rental = find(id);
        User user = currentUser(email);
        if (user.getRole() != Role.ADMIN && !rental.getUser().getId().equals(user.getId())) {
            throw new ForbiddenException("Este alquiler pertenece a otro usuario");
        }
        return rental;
    }

    private static BigDecimal damageCharges(Rental r) {
        return r.getDamages().stream().map(DamageReport::getDamageCost).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal paid(Rental r) {
        return r.getPayments().stream().map(Payment::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal balance(Rental r) {
        return r.getTotalAmount().add(damageCharges(r)).subtract(paid(r));
    }

    private static RentalResponse toResponse(Rental r) {
        return new RentalResponse(r.getId(), r.getUser().getId(), r.getTool().getId(), r.getTool().getName(),
                r.getRentalDate(), r.getReturnDate(), r.getActualReturnDate(), r.getRentalStatus(), r.getTotalAmount(),
                damageCharges(r), paid(r), balance(r));
    }
}
