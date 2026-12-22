package com.banking.accountservice.infraestructura.web.controladores.reporte.dtos;

import java.time.LocalDate;
import java.util.List;

/** Estado de cuenta: cliente, rango consultado y sus cuentas con detalle de movimientos. */
public record ReporteRespuestaDto(ClienteReporteDto cliente, LocalDate fechaInicio, LocalDate fechaFin,
                                  List<CuentaReporteDto> cuentas) {
}
