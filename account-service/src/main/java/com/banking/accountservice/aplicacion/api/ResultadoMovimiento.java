package com.banking.accountservice.aplicacion.api;

/** Resultado de registrar un movimiento: {@code creado} es false si la clave de idempotencia ya existía. */
public record ResultadoMovimiento(MovimientoDetalle movimiento, boolean creado) {
}
