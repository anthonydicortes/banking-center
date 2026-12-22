package com.banking.accountservice.infraestructura.web.controladores.cuenta.dtos;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;

/** Cuerpo de las solicitudes de creación y actualización de una cuenta. */
public record CuentaSolicitudDto(
        @NotBlank(message = "es obligatorio")
        @Pattern(regexp = "\\d{1,20}", message = "debe contener solo dígitos (máximo 20)") String numeroCuenta,
        @NotNull(message = "es obligatorio")
        @Pattern(regexp = "Ahorros|Corriente", message = "debe ser 'Ahorros' o 'Corriente'") String tipo,
        @NotNull(message = "es obligatorio")
        @PositiveOrZero(message = "no puede ser negativo")
        @Digits(integer = 17, fraction = 2, message = "admite máximo 17 enteros y 2 decimales") BigDecimal saldoInicial,
        @NotNull(message = "es obligatorio") Boolean estado,
        @NotNull(message = "es obligatorio") Long clienteId) {
}
