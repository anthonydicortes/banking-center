package com.banking.accountservice.aplicacion.api;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Casos de uso de movimientos (CU-M1..CU-M4). Los errores de negocio llegan como excepciones de dominio:
 * CuentaNoEncontradaException, MovimientoNoEncontradoException, SaldoNoDisponibleException,
 * MovimientoNoCorregibleException y MovimientoDuplicadoException.
 */
public interface MovimientoServicio {

    CompletableFuture<List<MovimientoDetalle>> listar();

    CompletableFuture<MovimientoDetalle> consultarPorId(Long id);

    /** Registra un movimiento; si la clave de idempotencia ya existe devuelve el guardado con {@code creado=false}. */
    CompletableFuture<ResultadoMovimiento> registrar(String numeroCuenta, BigDecimal valor, UUID claveIdempotencia);

    /** Corrige un movimiento: registra su reverso y el movimiento con el valor nuevo, en una transacción. */
    CompletableFuture<MovimientoDetalle> corregir(Long id, BigDecimal nuevoValor, UUID claveIdempotencia);
}
