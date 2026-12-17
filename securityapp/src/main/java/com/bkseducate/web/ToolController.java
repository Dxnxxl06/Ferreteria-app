package com.bkseducate.web;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.bkseducate.domain.model.ToolStatus;
import com.bkseducate.service.ToolService;
import com.bkseducate.web.dto.Dtos.ToolRequest;
import com.bkseducate.web.dto.Dtos.ToolResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/tools")
public class ToolController {

    private final ToolService tools;

    public ToolController(ToolService tools) {
        this.tools = tools;
    }

    @GetMapping
    public List<ToolResponse> list(@RequestParam(required = false) ToolStatus status) {
        return tools.list(status);
    }

    @GetMapping("/{id}")
    public ToolResponse get(@PathVariable String id) {
        return tools.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ToolResponse create(@Valid @RequestBody ToolRequest req) {
        return tools.create(req);
    }

    @PutMapping("/{id}")
    public ToolResponse update(@PathVariable String id, @Valid @RequestBody ToolRequest req) {
        return tools.update(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        tools.delete(id);
    }
}
