package com.coworkhub.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MissingServletRequestParameterException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void businessRuleViolationsRespondWithConflictAndCode() {
        var response = handler.handleValidationRule(
                new ValidationException("RN-03", "La reserva está fuera del horario de la sede"));

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("RN-03", response.getBody().codigo());
    }

    @Test
    void duplicateResourcesRespondWithRn11() {
        var response = handler.handleDuplicate(
                new DuplicateResourceException("Ya existe un miembro con ese documento"));

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("RN-11", response.getBody().codigo());
    }

    @Test
    void missingParameterRespondsWith400() {
        var response = handler.handleMissingParameter(
                new MissingServletRequestParameterException("fecha", "LocalDate"));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("VALIDACION", response.getBody().codigo());
    }

    @Test
    void notFoundRespondsWith404() {
        var response = handler.handleNotFound(new NotFoundException("Miembro", 99L));

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("NO_ENCONTRADO", response.getBody().codigo());
    }
}
