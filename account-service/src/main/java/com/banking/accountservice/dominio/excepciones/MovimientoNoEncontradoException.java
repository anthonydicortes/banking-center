package com.banking.accountservice.dominio.excepciones;

public class MovimientoNoEncontradoException extends RuntimeException {

    public MovimientoNoEncontradoException(Long id) {
        super("El movimiento con id " + id + " no existe");
    }
}
