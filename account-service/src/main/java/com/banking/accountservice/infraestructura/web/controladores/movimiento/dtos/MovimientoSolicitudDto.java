package com.banking.accountservice.infraestructura.web.controladores.movimiento.dtos;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;

/** Cuerpo de POST /movimientos: el valor es positivo en depósitos y negativo en retiros. */
public record MovimientoSolicitudDto(
        @NotBlank(message = "es obligatorio")
        @Pattern(regexp = "\\d{1,20}", message = "debe contener solo dígitos (máximo 20)") String numeroCuenta,
        @NotNull(message = "es obligatorio") BigDecimal valor) {

    @AssertTrue(message = "no puede ser cero")
    public boolean isValorDiferenteDeCero() {
        return valor == null || valor.signum() != 0;
    }
}
