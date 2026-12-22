package com.banking.accountservice.infraestructura.web.controladores.reporte.dtos;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record MovimientoReporteDto(Long id, LocalDateTime fecha, String tipo, BigDecimal valor, BigDecimal saldo,
                                   Long reversaDe) {
}
