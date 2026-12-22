package com.banking.accountservice.infraestructura.persistencia;

import com.banking.accountservice.aplicacion.spi.MovimientoRepositorio;
import com.banking.accountservice.dominio.entidades.Movimiento;
import com.banking.accountservice.dominio.excepciones.MovimientoDuplicadoException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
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
    public List<Movimiento> listar() {
        return jpa.findAllByOrderByFechaDescIdDesc().stream().map(mapeador::aDominio).toList();
    }

    @Override
    public Optional<Movimiento> buscarPorId(Long id) {
        return jpa.findById(id).map(mapeador::aDominio);
    }

    @Override
    public List<Movimiento> listarDeCuentaEntre(Long cuentaId, LocalDateTime desde, LocalDateTime hasta) {
        return jpa.findByCuentaIdAndFechaGreaterThanEqualAndFechaLessThanOrderByFechaAscIdAsc(cuentaId, desde, hasta)
                .stream().map(mapeador::aDominio).toList();
    }

    @Override
    public Optional<Movimiento> buscarPorClaveIdempotencia(UUID claveIdempotencia) {
        return jpa.findByClaveIdempotencia(claveIdempotencia).map(mapeador::aDominio);
    }

    @Override
    public Optional<Movimiento> buscarUltimoDeCuenta(Long cuentaId) {
        return jpa.findFirstByCuentaIdOrderByIdDesc(cuentaId).map(mapeador::aDominio);
    }

    @Override
    public boolean existeReversaDe(Long id) {
        return jpa.existsByReversaDe(id);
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
