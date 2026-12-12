package com.coworkhub.dto;

import com.coworkhub.domain.MemberStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public final class MemberDtos {

    private MemberDtos() {
    }

    public record CreateRequest(
            @NotBlank @Size(max = 40) String documentNumber,
            @NotBlank @Size(max = 150) String fullName,
            @NotBlank @Email @Size(max = 150) String email,
            @NotNull Long planId,
            @NotBlank @Size(min = 3, max = 80) String username,
            @NotBlank @Size(min = 6, max = 60) String password) {
    }

    public record UpdateRequest(
            @NotBlank @Size(max = 150) String fullName,
            @NotBlank @Email @Size(max = 150) String email,
            @NotNull Long planId) {
    }

    public record Response(
            Long id,
            String documentNumber,
            String fullName,
            String email,
            MemberStatus status,
            Long planId,
            String planName,
            String username) {
    }

    public record ConsumptionResponse(
            Long memberId,
            String memberName,
            String month,
            BigDecimal includedHours,
            BigDecimal usedHours,
            BigDecimal remainingHours,
            BigDecimal excessHours,
            BigDecimal excessCost) {
    }
}
