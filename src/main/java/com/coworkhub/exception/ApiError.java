package com.coworkhub.exception;

import java.time.Instant;

/**
 * Cuerpo de error uniforme exigido por el enunciado:
 * {"error": "...", "codigo": "...", "timestamp": "..."}
 */
public record ApiError(String error, String codigo, Instant timestamp) {

    public static ApiError of(String error, String codigo) {
        return new ApiError(error, codigo, Instant.now());
    }
}
