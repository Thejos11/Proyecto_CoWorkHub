package com.coworkhub.exception;

/**
 * Duplicado detectado de forma explícita antes de llegar a la base. Responde 409.
 */
public class DuplicateResourceException extends RuntimeException {

    public DuplicateResourceException(String message) {
        super(message);
    }
}
