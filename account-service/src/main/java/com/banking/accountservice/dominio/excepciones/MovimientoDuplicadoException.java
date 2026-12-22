package com.banking.accountservice.dominio.excepciones;

/** Ya existe un movimiento con la misma clave de idempotencia. */
public class MovimientoDuplicadoException extends RuntimeException {

    public MovimientoDuplicadoException() {
        super("Ya existe un movimiento con la misma clave de idempotencia");
    }
}
