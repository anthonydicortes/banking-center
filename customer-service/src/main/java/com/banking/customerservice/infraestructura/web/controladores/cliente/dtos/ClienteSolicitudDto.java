package com.banking.customerservice.infraestructura.web.controladores.cliente.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import java.time.LocalDate;

/** Cuerpo de las solicitudes de creación y actualización de un cliente. */
public record ClienteSolicitudDto(
        @NotBlank(message = "es obligatorio") String nombre,
        @NotBlank(message = "es obligatorio") String genero,
        @NotNull(message = "es obligatoria") @Past(message = "debe ser una fecha pasada") LocalDate fechaNacimiento,
        @NotBlank(message = "es obligatoria") String identificacion,
        @NotBlank(message = "es obligatoria") String direccion,
        @NotBlank(message = "es obligatorio") String telefono,
        @NotBlank(message = "es obligatoria") String contrasena,
        @NotNull(message = "es obligatorio") Boolean estado) {
}
