package com.coworkhub.exception;

/**
 * Recurso inexistente. Responde 404.
 */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }

    public NotFoundException(String recurso, Long id) {
        super(recurso + " con id " + id + " no existe");
    }
}
