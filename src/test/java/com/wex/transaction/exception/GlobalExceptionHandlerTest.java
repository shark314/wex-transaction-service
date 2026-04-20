package com.wex.transaction.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void handleCurrencyExceptionReturnsBadRequestBody() {
        ResponseEntity<Map<String, String>> response =
                handler.handleCurrencyException(new CurrencyConversionException("Conversion failed"));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Conversion failed", response.getBody().get("error"));
    }

    @Test
    void handleNotFoundExceptionReturnsNotFoundBody() {
        ResponseEntity<Map<String, String>> response =
                handler.handleNotFoundException(new ResourceNotFoundException("Missing transaction"));

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals("Missing transaction", response.getBody().get("error"));
    }

    @Test
    void handleGeneralExceptionReturnsGenericServerErrorBody() {
        ResponseEntity<Map<String, String>> response =
                handler.handleGeneralException(new IllegalStateException("boom"));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals("An unexpected internal server error occurred.", response.getBody().get("error"));
    }
}
