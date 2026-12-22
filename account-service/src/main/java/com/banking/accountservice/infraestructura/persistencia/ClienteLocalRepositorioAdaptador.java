package com.banking.accountservice.infraestructura.persistencia;

import com.banking.accountservice.aplicacion.spi.ClienteLocalRepositorio;
import com.banking.accountservice.dominio.entidades.ClienteLocal;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class ClienteLocalRepositorioAdaptador implements ClienteLocalRepositorio {

    private final ClienteLocalJpaRepositorio jpa;
    private final ClienteLocalMapeador mapeador;

    public ClienteLocalRepositorioAdaptador(ClienteLocalJpaRepositorio jpa, ClienteLocalMapeador mapeador) {
        this.jpa = jpa;
        this.mapeador = mapeador;
    }

    @Override
    public Optional<ClienteLocal> buscarPorId(Long clienteId) {
        return jpa.findById(clienteId).map(mapeador::aDominio);
    }

    @Override
    public ClienteLocal guardar(ClienteLocal cliente) {
        return mapeador.aDominio(jpa.save(mapeador.aEntidad(cliente)));
    }

    @Override
    public void eliminar(Long clienteId) {
        jpa.deleteById(clienteId);
    }
}
