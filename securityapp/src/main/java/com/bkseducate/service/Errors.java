package com.bkseducate.service;

/** Excepciones de dominio; {@code GlobalExceptionHandler} las traduce a códigos HTTP. */
public final class Errors {

    private Errors() {
    }

    public static class NotFoundException extends RuntimeException {
        public NotFoundException(String message) {
            super(message);
        }
    }

    /** Regla de negocio violada (herramienta no disponible, pago mayor al saldo, etc.). */
    public static class BusinessException extends RuntimeException {
        public BusinessException(String message) {
            super(message);
        }
    }

    public static class ForbiddenException extends RuntimeException {
        public ForbiddenException(String message) {
            super(message);
        }
    }
}
