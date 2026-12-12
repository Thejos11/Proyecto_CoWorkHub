package com.coworkhub.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "membership_plans")
public class MembershipPlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(name = "included_hours_per_month", nullable = false)
    private Integer includedHoursPerMonth;

    @Column(name = "average_discount", nullable = false, precision = 5, scale = 2)
    private BigDecimal averageDiscount;

    @Column(name = "max_active_bookings", nullable = false)
    private Integer maxActiveBookings;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getIncludedHoursPerMonth() {
        return includedHoursPerMonth;
    }

    public void setIncludedHoursPerMonth(Integer includedHoursPerMonth) {
        this.includedHoursPerMonth = includedHoursPerMonth;
    }

    public BigDecimal getAverageDiscount() {
        return averageDiscount;
    }

    public void setAverageDiscount(BigDecimal averageDiscount) {
        this.averageDiscount = averageDiscount;
    }

    public Integer getMaxActiveBookings() {
        return maxActiveBookings;
    }

    public void setMaxActiveBookings(Integer maxActiveBookings) {
        this.maxActiveBookings = maxActiveBookings;
    }
}
