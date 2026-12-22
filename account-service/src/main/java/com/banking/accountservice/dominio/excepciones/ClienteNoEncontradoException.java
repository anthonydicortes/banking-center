package com.banking.accountservice.dominio.excepciones;

/** El cliente no está en la copia local de account-service. */
public class ClienteNoEncontradoException extends RuntimeException {

    public ClienteNoEncontradoException(Long clienteId) {
        super("El cliente con id " + clienteId + " no existe");
    }
}
