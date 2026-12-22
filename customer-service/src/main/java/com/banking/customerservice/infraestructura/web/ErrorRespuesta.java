package com.banking.customerservice.infraestructura.web;

import java.time.LocalDateTime;

/** Cuerpo JSON de todos los errores del servicio. */
public record ErrorRespuesta(LocalDateTime fecha, int estado, String error, String mensaje, String ruta) {
}
