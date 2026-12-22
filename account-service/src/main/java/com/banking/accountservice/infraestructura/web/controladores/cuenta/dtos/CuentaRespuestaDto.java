package com.banking.accountservice.infraestructura.web.controladores.cuenta.dtos;

import java.math.BigDecimal;

/** Representación pública de una cuenta. */
public record CuentaRespuestaDto(Long id, String numeroCuenta, String tipo, BigDecimal saldoInicial, boolean estado,
                                 Long clienteId) {
}
