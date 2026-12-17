package com.bkseducate.domain.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bkseducate.domain.model.DamageReport;

public interface DamageReportRepository extends JpaRepository<DamageReport, String> {
}
