package com.bkseducate.domain.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bkseducate.domain.model.Rental;

public interface RentalRepository extends JpaRepository<Rental, String> {
    List<Rental> findByUserId(String userId);

    boolean existsByToolId(String toolId);
}
