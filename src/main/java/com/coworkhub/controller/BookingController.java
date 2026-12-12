package com.coworkhub.controller;

import com.coworkhub.domain.BookingStatus;
import com.coworkhub.dto.BookingDtos;
import com.coworkhub.service.BookingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/reservas")
@Tag(name = "Reservas", description = "Reservas, servicios, confirmación, cancelación y finalización (RF-04 a RF-09)")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST','MEMBER')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crea una reserva y calcula su costo (RF-04, RN-01 a RN-07)")
    public BookingDtos.Response create(@Valid @RequestBody BookingDtos.CreateRequest request) {
        return bookingService.create(request);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST','MEMBER')")
    @Operation(summary = "Consulta una reserva (MEMBER solo la suya)")
    public BookingDtos.Response findById(@PathVariable Long id) {
        return bookingService.findById(id);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST','MEMBER')")
    @Operation(summary = "Lista reservas con filtros por miembro, fecha y estado")
    public List<BookingDtos.Response> findAll(
            @RequestParam(required = false) Long miembroId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) BookingStatus estado) {
        return bookingService.findAll(miembroId, fecha, estado);
    }

    @PostMapping("/{id}/servicios")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST','MEMBER')")
    @Operation(summary = "Agrega un servicio a una reserva PENDING (RF-06, RN-10)")
    public BookingDtos.Response addService(@PathVariable Long id,
                                           @Valid @RequestBody BookingDtos.AddServiceRequest request) {
        return bookingService.addService(id, request);
    }

    @DeleteMapping("/{id}/servicios/{serviceId}")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST','MEMBER')")
    @Operation(summary = "Quita un servicio de una reserva PENDING (RF-06, RN-10)")
    public BookingDtos.Response removeService(@PathVariable Long id, @PathVariable Long serviceId) {
        return bookingService.removeService(id, serviceId);
    }

    @PostMapping("/{id}/confirmar")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    @Operation(summary = "Confirma una reserva PENDING (RF-07, RN-09)")
    public BookingDtos.Response confirm(@PathVariable Long id) {
        return bookingService.confirm(id);
    }

    @PostMapping("/{id}/cancelar")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST','MEMBER')")
    @Operation(summary = "Cancela una reserva aplicando RN-08 (RF-08)")
    public BookingDtos.Response cancel(@PathVariable Long id) {
        return bookingService.cancel(id);
    }

    @PostMapping("/{id}/completar")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    @Operation(summary = "Marca una reserva CONFIRMED como COMPLETED (RF-09, RN-09)")
    public BookingDtos.Response complete(@PathVariable Long id) {
        return bookingService.complete(id);
    }
}
