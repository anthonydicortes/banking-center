package com.banking.accountservice.aplicacion.spi;

import com.banking.accountservice.dominio.entidades.ClienteLocal;
import java.util.Optional;

public interface ClienteLocalRepositorio {

    Optional<ClienteLocal> buscarPorId(Long clienteId);

    /** Inserta o reemplaza la copia del cliente. */
    ClienteLocal guardar(ClienteLocal cliente);

    /** Borra la copia; si no existe no hace nada. */
    void eliminar(Long clienteId);
}
