package com.banking.accountservice.infraestructura.web.controladores.reporte.dtos;

import java.math.BigDecimal;
import java.util.List;

/** Una cuenta del cliente con su saldo disponible actual y los movimientos del rango. */
public record CuentaReporteDto(Long id, String numeroCuenta, String tipo, boolean estado, BigDecimal saldoInicial,
                               BigDecimal saldoDisponible, BigDecimal totalDepositos, BigDecimal totalRetiros,
                               List<MovimientoReporteDto> movimientos) {
}
