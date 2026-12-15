package com.coworkhub.dto;

import com.coworkhub.domain.BookingStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class BookingDtos {

    private BookingDtos() {
    }

    public record ServiceItemRequest(
            @NotNull Long serviceId,
            @NotNull @Min(1) Integer quantity) {
    }

    @Schema(name = "BookingCreateRequest")
    public record CreateRequest(
            Long memberId,
            @NotNull Long roomId,
            @NotNull LocalDateTime startTime,
            @NotNull LocalDateTime endTime,
            @NotNull @Min(1) Integer attendees,
            List<@Valid ServiceItemRequest> services) {
    }

    public record AddServiceRequest(
            @NotNull Long serviceId,
            @NotNull @Min(1) Integer quantity) {
    }

    @Schema(name = "BookingItemResponse")
    public record ItemResponse(
            Long serviceId,
            String serviceName,
            Integer quantity,
            BigDecimal appliedUnitPrice,
            BigDecimal subtotal) {
    }

    @Schema(name = "BookingResponse")
    public record Response(
            Long id,
            Long memberId,
            String memberName,
            Long roomId,
            String roomName,
            String locationName,
            LocalDateTime startTime,
            LocalDateTime endTime,
            Integer attendees,
            BookingStatus status,
            BigDecimal roomCost,
            BigDecimal servicesCost,
            BigDecimal totalCost,
            BigDecimal cancellationFee,
            List<ItemResponse> items) {
    }
}
