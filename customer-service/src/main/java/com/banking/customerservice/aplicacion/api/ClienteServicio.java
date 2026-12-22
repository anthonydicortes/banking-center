package com.banking.customerservice.aplicacion.api;

import com.banking.customerservice.dominio.entidades.Cliente;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Casos de uso de clientes. */
public interface ClienteServicio {

    CompletableFuture<List<Cliente>> listar();

    /** Falla con {@code ClienteNoEncontradoException} si el cliente no existe. */
    CompletableFuture<Cliente> consultarPorId(Long id);

    /**
     * Crea el cliente. Si ya existe uno con la misma identificación devuelve ese cliente con {@code creado=false}
     * y no crea otro.
     */
    CompletableFuture<ResultadoCreacion> crear(Cliente nuevo);

    /**
     * Reemplaza todos los datos del cliente {@code id} con los de {@code datos} (su id se ignora).
     * Falla con {@code ClienteNoEncontradoException} o {@code ClienteDuplicadoException}.
     */
    CompletableFuture<Cliente> actualizar(Long id, Cliente datos);

    /** Elimina físicamente al cliente. Falla con {@code ClienteNoEncontradoException} si no existe. */
    CompletableFuture<Void> eliminar(Long id);
}
