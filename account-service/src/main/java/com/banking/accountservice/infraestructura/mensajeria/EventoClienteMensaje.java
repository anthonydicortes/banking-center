package com.banking.accountservice.infraestructura.mensajeria;

import java.time.LocalDateTime;
import java.util.UUID;

/** Contrato JSON del tópico {@code clientes.eventos.v1} publicado por customer-service. */
public record EventoClienteMensaje(UUID idEvento, String tipo, LocalDateTime fecha, Long clienteId, String nombre,
                                   Boolean estado) {
}
