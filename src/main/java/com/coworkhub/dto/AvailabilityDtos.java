package com.coworkhub.dto;

import com.coworkhub.domain.RoomType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;

public final class AvailabilityDtos {

    private AvailabilityDtos() {
    }

    @Schema(name = "AvailabilityResponse")
    public record Response(
            Long roomId,
            String roomName,
            RoomType type,
            Integer capacity,
            BigDecimal hourlyRate,
            Long locationId,
            String locationName,
            LocalTime openingTime,
            LocalTime closingTime,
            List<String> equipments) {
    }
}
