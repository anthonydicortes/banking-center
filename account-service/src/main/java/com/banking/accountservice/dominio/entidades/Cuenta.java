package com.banking.accountservice.dominio.entidades;

import org.springframework.util.Assert;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Cuenta bancaria de un cliente. El {@code id} lo genera la base de datos; {@code clienteId} es el id numérico del
 * cliente en customer-service.
 */
public record Cuenta(Long id, String numeroCuenta, TipoCuenta tipo, BigDecimal saldoInicial, Boolean estado,
                     Long clienteId) {

    public Cuenta {
        Assert.hasText(numeroCuenta, "El número de cuenta es obligatorio");
        Assert.notNull(tipo, "El tipo de cuenta es obligatorio");
        Assert.isTrue(saldoInicial != null && saldoInicial.signum() >= 0,
                "El saldo inicial es obligatorio y no puede ser negativo");
        Assert.notNull(estado, "El estado de la cuenta es obligatorio");
        Assert.notNull(clienteId, "El cliente de la cuenta es obligatorio");
        saldoInicial = saldoInicial.setScale(2, RoundingMode.HALF_UP);
    }
}
