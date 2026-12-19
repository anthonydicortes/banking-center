package com.banking.customerservice.infraestructura.web.controladores.cliente.dtos;

import java.time.LocalDate;

/** Representación pública de un cliente: nunca incluye la contraseña. */
public record ClienteRespuestaDto(Long clienteId, String nombre, String genero, LocalDate fechaNacimiento, int edad,
                                  String identificacion, String direccion, String telefono,
                                  boolean estado) {
}
