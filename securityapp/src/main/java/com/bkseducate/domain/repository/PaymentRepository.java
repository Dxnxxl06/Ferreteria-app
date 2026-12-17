package com.bkseducate.domain.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bkseducate.domain.model.Payment;

public interface PaymentRepository extends JpaRepository<Payment, String> {
}
