package com.bkseducate.domain.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bkseducate.domain.model.Tool;
import com.bkseducate.domain.model.ToolStatus;

public interface ToolRepository extends JpaRepository<Tool, String> {
    List<Tool> findByStatus(ToolStatus status);
}
