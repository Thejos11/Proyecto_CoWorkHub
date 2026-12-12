package com.coworkhub.controller;

import com.coworkhub.dto.CatalogDtos;
import com.coworkhub.service.AdditionalServiceService;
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
@RequestMapping("/api/servicios-adicionales")
@Tag(name = "Servicios adicionales", description = "Catálogo de servicios adicionales (RF-01)")
public class AdditionalServiceController {

    private final AdditionalServiceService service;

    public AdditionalServiceController(AdditionalServiceService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Lista los servicios adicionales")
    public List<CatalogDtos.ServiceResponse> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulta un servicio adicional")
    public CatalogDtos.ServiceResponse findById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crea un servicio adicional (solo ADMIN)")
    public CatalogDtos.ServiceResponse create(@Valid @RequestBody CatalogDtos.ServiceRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Actualiza un servicio adicional (solo ADMIN)")
    public CatalogDtos.ServiceResponse update(@PathVariable Long id,
                                              @Valid @RequestBody CatalogDtos.ServiceRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Elimina un servicio sin uso (solo ADMIN, RN-12)")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
