package com.coworkhub.service;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Cálculos de RN-07 y RN-08 aislados para poder probarlos sin base de datos.
 */
@Component
public class BookingCostCalculator {

    public BigDecimal durationHours(LocalDateTime start, LocalDateTime end) {
        long minutes = Duration.between(start, end).toMinutes();
        return BigDecimal.valueOf(minutes)
                .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
    }

    /**
     * Cobra únicamente las horas excedentes del plan, aplicando el descuento promedio.
     */
    public BigDecimal roomCost(BigDecimal hourlyRate,
                               BigDecimal discountPercent,
                               int includedHours,
                               BigDecimal consumedHoursBefore,
                               BigDecimal durationHours) {
        BigDecimal included = BigDecimal.valueOf(includedHours);
        BigDecimal excessBefore = consumedHoursBefore.subtract(included).max(BigDecimal.ZERO);
        BigDecimal excessAfter = consumedHoursBefore.add(durationHours).subtract(included).max(BigDecimal.ZERO);
        BigDecimal excessHours = excessAfter.subtract(excessBefore).max(BigDecimal.ZERO);

        BigDecimal factor = BigDecimal.ONE.subtract(
                discountPercent.divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));
        return excessHours.multiply(hourlyRate).multiply(factor).setScale(2, RoundingMode.HALF_UP);
    }
}
