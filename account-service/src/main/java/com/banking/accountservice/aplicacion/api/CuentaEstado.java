package com.banking.accountservice.aplicacion.api;

import com.banking.accountservice.dominio.entidades.Cuenta;
import com.banking.accountservice.dominio.entidades.Movimiento;
import java.math.BigDecimal;
import java.util.List;

/** Modelo de lectura: una cuenta con su saldo disponible y los movimientos del rango consultado. */
public record CuentaEstado(Cuenta cuenta, BigDecimal saldoDisponible, List<Movimiento> movimientos) {

    /** Suma de los valores positivos del rango. */
    public BigDecimal totalDepositos() {
        return movimientos.stream().map(Movimiento::valor).filter(v -> v.signum() > 0)
                .reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
    }

    /** Suma de los valores negativos del rango (resultado negativo). */
    public BigDecimal totalRetiros() {
        return movimientos.stream().map(Movimiento::valor).filter(v -> v.signum() < 0)
                .reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
    }
}
