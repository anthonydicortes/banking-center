package com.banking.customerservice.aplicacion.api;

import com.banking.customerservice.dominio.entidades.Cliente;

/** Resultado de crear un cliente: {@code creado} es false cuando ya existía uno con esa identificación. */
public record ResultadoCreacion(Cliente cliente, boolean creado) {
}
