package com.bkseducate.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bkseducate.domain.model.Tool;
import com.bkseducate.domain.model.ToolStatus;
import com.bkseducate.domain.repository.RentalRepository;
import com.bkseducate.domain.repository.ToolRepository;
import com.bkseducate.service.Errors.BusinessException;
import com.bkseducate.service.Errors.NotFoundException;
import com.bkseducate.web.dto.Dtos.ToolRequest;
import com.bkseducate.web.dto.Dtos.ToolResponse;

@Service
public class ToolService {

    private final ToolRepository tools;
    private final RentalRepository rentals;

    public ToolService(ToolRepository tools, RentalRepository rentals) {
        this.tools = tools;
        this.rentals = rentals;
    }

    @Transactional(readOnly = true)
    public List<ToolResponse> list(ToolStatus status) {
        List<Tool> found = status == null ? tools.findAll() : tools.findByStatus(status);
        return found.stream().map(ToolService::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ToolResponse get(String id) {
        return toResponse(find(id));
    }

    @Transactional
    public ToolResponse create(ToolRequest req) {
        Tool tool = new Tool();
        apply(tool, req);
        return toResponse(tools.save(tool));
    }

    @Transactional
    public ToolResponse update(String id, ToolRequest req) {
        Tool tool = find(id);
        if (tool.getStatus() == ToolStatus.RENTED && req.status() != null && req.status() != ToolStatus.RENTED) {
            throw new BusinessException("No se puede cambiar el estado de una herramienta alquilada; regístrala como devuelta primero");
        }
        apply(tool, req);
        return toResponse(tools.save(tool));
    }

    @Transactional
    public void delete(String id) {
        Tool tool = find(id);
        if (rentals.existsByToolId(id)) {
            throw new BusinessException("La herramienta tiene alquileres registrados; ponla en MAINTENANCE en lugar de borrarla");
        }
        tools.delete(tool);
    }

    Tool find(String id) {
        return tools.findById(id).orElseThrow(() -> new NotFoundException("Herramienta no encontrada: " + id));
    }

    private static void apply(Tool tool, ToolRequest req) {
        tool.setName(req.name().trim());
        tool.setType(req.type());
        tool.setDescription(req.description());
        tool.setProviderId(req.providerId());
        tool.setPricePerDay(req.pricePerDay());
        if (req.status() != null) {
            tool.setStatus(req.status());
        }
    }

    public static ToolResponse toResponse(Tool t) {
        return new ToolResponse(t.getId(), t.getName(), t.getType(), t.getStatus(), t.getDescription(),
                t.getProviderId(), t.getPricePerDay());
    }
}
