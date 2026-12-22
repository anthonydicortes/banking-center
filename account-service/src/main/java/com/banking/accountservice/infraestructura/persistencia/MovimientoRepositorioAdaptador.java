package com.banking.accountservice.infraestructura.persistencia;

import com.banking.accountservice.aplicacion.spi.MovimientoRepositorio;
import com.banking.accountservice.dominio.entidades.Movimiento;
import com.banking.accountservice.dominio.excepciones.MovimientoDuplicadoException;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

@Repository
public class MovimientoRepositorioAdaptador implements MovimientoRepositorio {

    private final MovimientoJpaRepositorio jpa;
    private final MovimientoMapeador mapeador;

    public MovimientoRepositorioAdaptador(MovimientoJpaRepositorio jpa, MovimientoMapeador mapeador) {
        this.jpa = jpa;
        this.mapeador = mapeador;
    }

    @Override
    public boolean existePorClaveIdempotencia(UUID claveIdempotencia) {
        return jpa.existsByClaveIdempotencia(claveIdempotencia);
    }

    @Override
    public Movimiento crear(Movimiento nuevo) {
        try {
            return mapeador.aDominio(jpa.saveAndFlush(mapeador.aEntidad(nuevo)));
        } catch (DataIntegrityViolationException e) {
            throw new MovimientoDuplicadoException();
        }
    }
}
