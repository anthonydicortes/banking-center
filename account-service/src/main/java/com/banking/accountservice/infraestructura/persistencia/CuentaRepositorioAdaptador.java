package com.banking.accountservice.infraestructura.persistencia;

import com.banking.accountservice.aplicacion.spi.CuentaRepositorio;
import com.banking.accountservice.dominio.entidades.Cuenta;
import com.banking.accountservice.dominio.excepciones.CuentaDuplicadaException;
import com.banking.accountservice.dominio.excepciones.CuentaNoEncontradaException;
import java.util.List;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

@Repository
public class CuentaRepositorioAdaptador implements CuentaRepositorio {

    private final CuentaJpaRepositorio jpa;
    private final CuentaMapeador mapeador;

    public CuentaRepositorioAdaptador(CuentaJpaRepositorio jpa, CuentaMapeador mapeador) {
        this.jpa = jpa;
        this.mapeador = mapeador;
    }

    @Override
    public List<Cuenta> listar() {
        return mapeador.aDominio(jpa.findAll());
    }

    @Override
    public List<Cuenta> listarPorClienteId(Long clienteId) {
        return mapeador.aDominio(jpa.findByClienteIdOrderByIdAsc(clienteId));
    }

    @Override
    public Optional<Cuenta> buscarPorId(Long id) {
        return jpa.findById(id).map(mapeador::aDominio);
    }

    @Override
    public Optional<Cuenta> buscarPorNumeroCuenta(String numeroCuenta) {
        return jpa.findByNumeroCuenta(numeroCuenta).map(mapeador::aDominio);
    }

    @Override
    public Optional<Cuenta> buscarPorNumeroCuentaParaActualizar(String numeroCuenta) {
        return jpa.findConBloqueoByNumeroCuenta(numeroCuenta).map(mapeador::aDominio);
    }

    @Override
    public Optional<Cuenta> buscarPorIdParaActualizar(Long id) {
        return jpa.findConBloqueoById(id).map(mapeador::aDominio);
    }

    @Override
    public Cuenta crear(Cuenta nueva) {
        try {
            return mapeador.aDominio(jpa.saveAndFlush(mapeador.aEntidad(nueva)));
        } catch (DataIntegrityViolationException e) {
            throw new CuentaDuplicadaException();
        }
    }

    @Override
    public Cuenta actualizar(Cuenta cuenta) {
        CuentaJpaEntity entidad = jpa.findById(cuenta.id())
                .orElseThrow(() -> new CuentaNoEncontradaException(cuenta.id()));
        mapeador.actualizar(cuenta, entidad);
        try {
            return mapeador.aDominio(jpa.saveAndFlush(entidad));
        } catch (DataIntegrityViolationException e) {
            throw new CuentaDuplicadaException();
        }
    }

    @Override
    public void eliminar(Long id) {
        jpa.deleteById(id);
    }
}
