package com.coworkhub.exception;

/**
 * Violación de una regla de negocio (RN-01 .. RN-13). Responde 409.
 */
public class BusinessRuleException extends RuntimeException {

    private final String codigo;

    public BusinessRuleException(String codigo, String message) {
        super(message);
        this.codigo = codigo;
    }

    public String getCodigo() {
        return codigo;
    }
}
