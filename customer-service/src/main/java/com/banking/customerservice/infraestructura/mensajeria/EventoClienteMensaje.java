package com.banking.customerservice.infraestructura.mensajeria;

import java.time.LocalDateTime;
import java.util.UUID;

/** Contrato JSON del tópico {@code clientes.eventos.v1}. Cambiarlo exige un tópico nuevo (v2). */
public record EventoClienteMensaje(UUID idEvento, String tipo, LocalDateTime fecha, Long clienteId, String nombre,
                                   Boolean estado) {
}
