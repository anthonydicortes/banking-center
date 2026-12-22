package com.banking.accountservice.dominio.excepciones;

/** Ya existe otra cuenta con el mismo número de cuenta. */
public class CuentaDuplicadaException extends RuntimeException {

    public CuentaDuplicadaException() {
        super("Ya existe una cuenta con el mismo número de cuenta");
    }
}
