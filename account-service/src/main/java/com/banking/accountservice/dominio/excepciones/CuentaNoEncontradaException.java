package com.banking.accountservice.dominio.excepciones;

/** La cuenta solicitada no existe. */
public class CuentaNoEncontradaException extends RuntimeException {

    public CuentaNoEncontradaException(Long id) {
        super("La cuenta con id " + id + " no existe");
    }

    public CuentaNoEncontradaException(String numeroCuenta) {
        super("La cuenta con número " + numeroCuenta + " no existe");
    }
}
