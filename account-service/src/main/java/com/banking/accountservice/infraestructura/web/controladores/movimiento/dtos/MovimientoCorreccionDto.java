package com.banking.accountservice.infraestructura.web.controladores.movimiento.dtos;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/** Cuerpo de PUT /movimientos/{id}: el valor con el que se corrige el movimiento. */
public record MovimientoCorreccionDto(@NotNull(message = "es obligatorio") BigDecimal valor) {

    @AssertTrue(message = "no puede ser cero")
    public boolean isValorDiferenteDeCero() {
        return valor == null || valor.signum() != 0;
    }
}
