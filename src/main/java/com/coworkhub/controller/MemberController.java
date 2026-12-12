package com.coworkhub.controller;

import com.coworkhub.domain.MemberStatus;
import com.coworkhub.dto.MemberDtos;
import com.coworkhub.service.MemberService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/miembros")
@Tag(name = "Miembros", description = "Gestión de miembros y su cuenta de usuario (RF-02, RF-10)")
public class MemberController {

    private final MemberService memberService;

    public MemberController(MemberService memberService) {
        this.memberService = memberService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    @Operation(summary = "Lista miembros con filtros opcionales por nombre y estado")
    public List<MemberDtos.Response> findAll(@RequestParam(required = false) String nombre,
                                             @RequestParam(required = false) MemberStatus estado) {
        return memberService.findAll(nombre, estado);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST','MEMBER')")
    @Operation(summary = "Consulta un miembro (MEMBER solo el suyo)")
    public MemberDtos.Response findById(@PathVariable Long id) {
        return memberService.findById(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registra un miembro y su cuenta de usuario")
    public MemberDtos.Response create(@Valid @RequestBody MemberDtos.CreateRequest request) {
        return memberService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    @Operation(summary = "Actualiza nombre, email y plan del miembro")
    public MemberDtos.Response update(@PathVariable Long id,
                                      @Valid @RequestBody MemberDtos.UpdateRequest request) {
        return memberService.update(id, request);
    }

    @PatchMapping("/{id}/suspender")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    @Operation(summary = "Suspende un miembro")
    public MemberDtos.Response suspend(@PathVariable Long id) {
        return memberService.suspend(id);
    }

    @PatchMapping("/{id}/activar")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    @Operation(summary = "Reactiva un miembro")
    public MemberDtos.Response activate(@PathVariable Long id) {
        return memberService.activate(id);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Elimina un miembro sin reservas (RN-12)")
    public void delete(@PathVariable Long id) {
        memberService.delete(id);
    }

    @GetMapping("/{id}/consumo-mensual")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST','MEMBER')")
    @Operation(summary = "Consumo mensual del miembro (RF-10)")
    public MemberDtos.ConsumptionResponse consumption(@PathVariable Long id,
                                                      @RequestParam("mes") String mes) {
        return memberService.consumption(id, mes);
    }
}
