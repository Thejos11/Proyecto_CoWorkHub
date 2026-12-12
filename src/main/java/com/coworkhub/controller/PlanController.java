package com.coworkhub.controller;

import com.coworkhub.dto.CatalogDtos;
import com.coworkhub.service.PlanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/planes")
@Tag(name = "Planes", description = "Planes de membresía (RF-01)")
public class PlanController {

    private final PlanService planService;

    public PlanController(PlanService planService) {
        this.planService = planService;
    }

    @GetMapping
    @Operation(summary = "Lista los planes")
    public List<CatalogDtos.PlanResponse> findAll() {
        return planService.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulta un plan")
    public CatalogDtos.PlanResponse findById(@PathVariable Long id) {
        return planService.findById(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crea un plan (solo ADMIN)")
    public CatalogDtos.PlanResponse create(@Valid @RequestBody CatalogDtos.PlanRequest request) {
        return planService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Actualiza un plan (solo ADMIN)")
    public CatalogDtos.PlanResponse update(@PathVariable Long id,
                                           @Valid @RequestBody CatalogDtos.PlanRequest request) {
        return planService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Elimina un plan sin miembros (solo ADMIN, RN-12)")
    public void delete(@PathVariable Long id) {
        planService.delete(id);
    }
}
