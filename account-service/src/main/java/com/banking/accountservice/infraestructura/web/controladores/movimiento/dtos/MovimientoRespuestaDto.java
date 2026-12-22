package com.banking.accountservice.infraestructura.web.controladores.movimiento.dtos;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record MovimientoRespuestaDto(Long id, Long cuentaId, String numeroCuenta, LocalDateTime fecha, String tipo,
                                     BigDecimal valor, BigDecimal saldo, Long reversaDe) {
}
