package com.bkseducate.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.bkseducate.domain.model.PaymentMethod;
import com.bkseducate.domain.model.RentalStatus;
import com.bkseducate.domain.model.Role;
import com.bkseducate.domain.model.ToolStatus;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Contratos de entrada y salida de la API, agrupados para no dispersar el paquete. */
public final class Dtos {

    private Dtos() {
    }

    // ---------- Auth ----------
    public record RegisterRequest(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8, max = 72, message = "debe tener entre 8 y 72 caracteres") String password) {
    }

    public record UserResponse(String id, String name, String email, Role role) {
    }

    // ---------- Tools ----------
    public record ToolRequest(
            @NotBlank @Size(max = 120) String name,
            @Size(max = 60) String type,
            @Size(max = 500) String description,
            String providerId,
            @NotNull @DecimalMin(value = "0.01", message = "debe ser mayor que 0") BigDecimal pricePerDay,
            ToolStatus status) {
    }

    public record ToolResponse(String id, String name, String type, ToolStatus status, String description,
            String providerId, BigDecimal pricePerDay) {
    }

    // ---------- Rentals ----------
    public record RentalRequest(@NotBlank String toolId, @NotNull LocalDate returnDate) {
    }

    public record RentalResponse(String id, String userId, String toolId, String toolName, LocalDate rentalDate,
            LocalDate returnDate, LocalDate actualReturnDate, RentalStatus rentalStatus, BigDecimal rentalAmount,
            BigDecimal damageCharges, BigDecimal paid, BigDecimal balance) {
    }

    // ---------- Payments & damages ----------
    public record PaymentRequest(
            @NotNull @DecimalMin(value = "0.01", message = "debe ser mayor que 0") BigDecimal amount,
            @NotNull PaymentMethod method) {
    }

    public record PaymentResponse(String id, String rentalId, LocalDate paymentDate, PaymentMethod paymentMethod,
            BigDecimal totalAmount) {
    }

    public record DamageRequest(
            @NotBlank @Size(max = 500) String description,
            @NotNull @DecimalMin(value = "0.00") BigDecimal cost) {
    }

    public record DamageResponse(String id, String rentalId, String damageDescription, BigDecimal damageCost) {
    }
}
