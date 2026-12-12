package com.coworkhub.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Pruebas puras de RN-07: el plan cubre horas y solo se cobran los excedentes
 * aplicando el descuento promedio.
 */
class BookingCostCalculatorTest {

    private final BookingCostCalculator calculator = new BookingCostCalculator();

    @Test
    void durationHoursConvertsMinutesToHoursWithTwoDecimals() {
        LocalDateTime start = LocalDateTime.of(2026, 6, 1, 10, 0);
        assertEquals(new BigDecimal("1.50"),
                calculator.durationHours(start, start.plusMinutes(90)));
    }

    @Test
    void roomCostIsZeroWhileThePlanHasIncludedHours() {
        BigDecimal cost = calculator.roomCost(
                new BigDecimal("50000.00"), new BigDecimal("10.00"), 10,
                new BigDecimal("4.00"), new BigDecimal("2.00"));

        assertEquals(0, cost.compareTo(BigDecimal.ZERO));
    }

    @Test
    void roomCostChargesOnlyTheHoursThatExceedThePlan() {
        BigDecimal cost = calculator.roomCost(
                new BigDecimal("50000.00"), new BigDecimal("10.00"), 10,
                new BigDecimal("9.00"), new BigDecimal("3.00"));

        // 2 horas excedentes * 50000 * (1 - 0.10) = 90000.00
        assertEquals(new BigDecimal("90000.00"), cost);
    }

    @Test
    void roomCostAppliesTheDiscountToAllExcessHours() {
        BigDecimal cost = calculator.roomCost(
                new BigDecimal("80000.00"), new BigDecimal("20.00"), 5,
                new BigDecimal("5.00"), new BigDecimal("2.00"));

        // 2 horas excedentes * 80000 * 0.80 = 128000.00
        assertEquals(new BigDecimal("128000.00"), cost);
    }

    @Test
    void durationHoursRoundsHalfUp() {
        LocalDateTime start = LocalDateTime.of(2026, 6, 1, 10, 0);
        assertEquals(new BigDecimal("0.50"),
                calculator.durationHours(start, start.plusMinutes(30)));
    }
}
