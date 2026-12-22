package com.banking.customerservice.infraestructura.persistencia;

import com.banking.customerservice.aplicacion.spi.ClienteRepositorio;
import com.banking.customerservice.dominio.entidades.Cliente;
import com.banking.customerservice.dominio.excepciones.ClienteDuplicadoException;
import com.banking.customerservice.dominio.excepciones.ClienteNoEncontradoException;
import java.util.List;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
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

    @Override
    public Optional<Cliente> buscarPorIdentificacion(String identificacion) {
        return jpa.findByIdentificacion(identificacion).map(mapeador::aDominio);
    }

    @Override
    public Cliente crear(Cliente nuevo) {
        try {
            return mapeador.aDominio(jpa.saveAndFlush(mapeador.aEntidad(nuevo)));
        } catch (DataIntegrityViolationException e) {
            throw new ClienteDuplicadoException();
        }
    }

    @Override
    public Cliente actualizar(Cliente cliente) {
        ClienteJpaEntity entidad = jpa.findById(cliente.getId())
                .orElseThrow(() -> new ClienteNoEncontradoException(cliente.getId()));
        mapeador.actualizar(cliente, entidad);
        try {
            return mapeador.aDominio(jpa.saveAndFlush(entidad));
        } catch (DataIntegrityViolationException e) {
            throw new ClienteDuplicadoException();
        }
    }

    @Override
    public void eliminar(Long id) {
        jpa.deleteById(id);
    }
}
