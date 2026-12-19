package com.banking.customerservice.infraestructura.persistencia;

import com.banking.customerservice.aplicacion.spi.ClienteRepositorio;
import com.banking.customerservice.dominio.entidades.Cliente;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class ClienteRepositorioAdaptador implements ClienteRepositorio {

    private final ClienteJpaRepositorio jpa;
    private final ClienteMapeador mapeador;

    public ClienteRepositorioAdaptador(ClienteJpaRepositorio jpa, ClienteMapeador mapeador) {
        this.jpa = jpa;
        this.mapeador = mapeador;
    }

    @Override
    public List<Cliente> listar() {
        return mapeador.aDominio(jpa.findAll());
    }

    @Override
    public Optional<Cliente> buscarPorId(Long id) {
        return jpa.findById(id).map(mapeador::aDominio);
    }
}
