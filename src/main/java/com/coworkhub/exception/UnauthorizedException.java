package com.coworkhub.exception;

/**
 * Credenciales inválidas o token ausente/vencido. Responde 401.
 */
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
