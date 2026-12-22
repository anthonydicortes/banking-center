package com.banking.accountservice.aplicacion.spi;

import com.banking.accountservice.dominio.entidades.Movimiento;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MovimientoRepositorio {

    /** Todos los movimientos, el más reciente primero. */
    List<Movimiento> listar();

    Optional<Movimiento> buscarPorId(Long id);

    /** Movimientos de la cuenta con {@code desde <= fecha < hasta}, del más antiguo al más reciente. */
    List<Movimiento> listarDeCuentaEntre(Long cuentaId, LocalDateTime desde, LocalDateTime hasta);

    Optional<Movimiento> buscarPorClaveIdempotencia(UUID claveIdempotencia);

    /** Último movimiento registrado de la cuenta: su saldo es el saldo disponible. */
    Optional<Movimiento> buscarUltimoDeCuenta(Long cuentaId);

    /** Indica si ya existe un reverso del movimiento {@code id}. */
    boolean existeReversaDe(Long id);

    boolean existePorClaveIdempotencia(UUID claveIdempotencia);

    /** Inserta un movimiento nuevo. Lanza MovimientoDuplicadoException si su clave de idempotencia ya existe. */
    Movimiento crear(Movimiento nuevo);
}
