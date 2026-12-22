package com.banking.accountservice.dominio.eventos;

import java.time.LocalDateTime;
import java.util.UUID;
import org.springframework.util.Assert;

/** Evento recibido de customer-service sobre un cliente. */
public record EventoCliente(UUID idEvento, TipoEventoCliente tipo, LocalDateTime fecha, Long clienteId, String nombre,
                            Boolean estado) {

    public EventoCliente {
        Assert.notNull(idEvento, "El id del evento es obligatorio");
        Assert.notNull(tipo, "El tipo del evento es obligatorio");
        Assert.notNull(fecha, "La fecha del evento es obligatoria");
        Assert.notNull(clienteId, "El id del cliente es obligatorio");
        Assert.hasText(nombre, "El nombre del cliente es obligatorio");
        Assert.notNull(estado, "El estado del cliente es obligatorio");
    }
}
