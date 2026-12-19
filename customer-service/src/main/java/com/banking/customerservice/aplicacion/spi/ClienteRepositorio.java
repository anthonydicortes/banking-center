package com.banking.customerservice.aplicacion.spi;

import com.banking.customerservice.dominio.entidades.Cliente;
import java.util.List;
import java.util.Optional;

public interface ClienteRepositorio {

    List<Cliente> listar();

    Optional<Cliente> buscarPorId(Long id);

    Optional<Cliente> buscarPorIdentificacion(String identificacion);

    /** Inserta un cliente nuevo. Lanza ClienteDuplicadoException si la identificación ya existe. */
    Cliente crear(Cliente nuevo);

    /** Reemplaza los datos del cliente existente {@code cliente.getId()}. Lanza ClienteDuplicadoException si viola una unicidad. */
    Cliente actualizar(Cliente cliente);

    void eliminar(Long id);
}
