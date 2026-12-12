package com.coworkhub.exception;

/**
 * Violación de una regla de negocio sobre los datos de la operación
 * (RN-02, RN-03, RN-04, RN-08 fuera de plazo). Responde 409, igual que el resto
 * de reglas de negocio, según la tabla de respuestas del enunciado.
 */
public class ValidationException extends RuntimeException {

    private final String codigo;

    public ValidationException(String codigo, String message) {
        super(message);
        this.codigo = codigo;
    }

    public String getCodigo() {
        return codigo;
    }
}
