package com.coworkhub.exception;

/**
 * El usuario autenticado no puede operar sobre el recurso pedido. Responde 403.
 */
public class ForbiddenOperationException extends RuntimeException {

    public ForbiddenOperationException(String message) {
        super(message);
    }
}
