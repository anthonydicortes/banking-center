package com.banking.accountservice.aplicacion.api;

import com.banking.accountservice.dominio.entidades.Cuenta;

/** Resultado de crear una cuenta: {@code creada} es false si ya existía una con el mismo número de cuenta. */
public record ResultadoCreacion(Cuenta cuenta, boolean creada) {
}
