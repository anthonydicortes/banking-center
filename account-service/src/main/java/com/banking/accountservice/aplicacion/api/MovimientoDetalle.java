package com.banking.accountservice.aplicacion.api;

import com.banking.accountservice.dominio.entidades.Movimiento;

/** Modelo de lectura: un movimiento con el número de su cuenta. */
public record MovimientoDetalle(Movimiento movimiento, String numeroCuenta) {
}
