package com.recallr.common.exception;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    private DataIntegrityViolationException violationWithState(String sqlState) {
        return new DataIntegrityViolationException("insert failed",
                new SQLException("value too long for type character varying(2048)", sqlState));
    }

    @Test
    void lengthViolationIsAClientError() {
        var response = handler.handleDataIntegrity(violationWithState("22001"));
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    void uniqueViolationIsAConflict() {
        var response = handler.handleDataIntegrity(violationWithState("23505"));
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    }
}
