package com.banking.customerservice.dominio.excepciones;

/** El cliente solicitado no existe. */
public class ClienteNoEncontradoException extends RuntimeException {

    public ClienteNoEncontradoException(Long id) {
        super("El cliente con id " + id + " no existe");
    }
}
