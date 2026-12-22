package com.banking.accountservice.dominio.excepciones;

public class RangoFechasInvalidoException extends RuntimeException {

    public RangoFechasInvalidoException(String mensaje) {
        super(mensaje);
    }
}
