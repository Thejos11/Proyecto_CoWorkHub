package com.coworkhub.dto;

import com.coworkhub.domain.RoomType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

public final class CatalogDtos {

    private CatalogDtos() {
    }

    // ---------------------------------------------------------------- Sedes

    public record LocationRequest(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Size(max = 80) String city,
            @NotBlank @Size(max = 200) String address,
            @NotNull LocalTime openingTime,
            @NotNull LocalTime closingTime) {
    }

    public record LocationResponse(
            Long id,
            String name,
            String city,
            String address,
            LocalTime openingTime,
            LocalTime closingTime) {
    }

    // ------------------------------------------------------------ Equipos

    public record EquipmentRequest(
            @NotBlank @Size(max = 100) String name) {
    }

    public record EquipmentResponse(
            Long id,
            String name) {
    }

    // --------------------------------------------------------------- Salas

    public record RoomRequest(
            @NotNull Long locationId,
            @NotBlank @Size(max = 120) String name,
            @NotNull RoomType type,
            @NotNull @Min(1) Integer capacity,
            @NotNull @DecimalMin("0.00") BigDecimal hourlyRate,
            boolean active,
            Set<Long> equipmentIds) {
    }

    public record RoomResponse(
            Long id,
            String name,
            RoomType type,
            Integer capacity,
            BigDecimal hourlyRate,
            boolean active,
            Long locationId,
            String locationName,
            List<EquipmentResponse> equipments) {
    }

    // --------------------------------------------------------------- Planes

    public record PlanRequest(
            @NotBlank @Size(max = 100) String name,
            @NotNull @Min(0) Integer includedHoursPerMonth,
            @NotNull @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal averageDiscount,
            @NotNull @Min(1) Integer maxActiveBookings) {
    }

    public record PlanResponse(
            Long id,
            String name,
            Integer includedHoursPerMonth,
            BigDecimal averageDiscount,
            Integer maxActiveBookings) {
    }

    // --------------------------------------------------- Servicios adicionales

    public record ServiceRequest(
            @NotBlank @Size(max = 100) String name,
            @NotNull @DecimalMin("0.00") BigDecimal unitPrice) {
    }

    public record ServiceResponse(
            Long id,
            String name,
            BigDecimal unitPrice) {
    }
}
