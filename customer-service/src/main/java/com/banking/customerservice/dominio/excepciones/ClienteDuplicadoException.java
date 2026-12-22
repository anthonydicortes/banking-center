package com.banking.customerservice.dominio.excepciones;

/** Ya existe otro cliente con la misma identificación. */
public class ClienteDuplicadoException extends RuntimeException {

    public ClienteDuplicadoException() {
        super("Ya existe un cliente con la misma identificación");
    }
}
