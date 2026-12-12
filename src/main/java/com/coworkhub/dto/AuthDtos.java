package com.coworkhub.dto;

import jakarta.validation.constraints.NotBlank;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank(message = "es obligatorio") String username,
            @NotBlank(message = "es obligatoria") String password) {
    }

    public record LoginResponse(
            String token,
            String tokenType,
            long expiresInSeconds,
            String username,
            String role,
            Long memberId) {
    }

    public record MeResponse(
            Long accountId,
            String username,
            String role,
            Long memberId,
            String memberName) {
    }
}
