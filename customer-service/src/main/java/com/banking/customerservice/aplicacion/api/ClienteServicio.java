package com.banking.customerservice.aplicacion.api;

import com.banking.customerservice.dominio.entidades.Cliente;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Casos de uso de consulta de clientes. */
public interface ClienteServicio {

    CompletableFuture<List<Cliente>> listar();

    /** Falla con {@code ClienteNoEncontradoException} si el cliente no existe. */
    CompletableFuture<Cliente> consultarPorId(Long id);
}
