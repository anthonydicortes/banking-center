package com.banking.customerservice.dominio.eventos;

import com.banking.customerservice.dominio.entidades.Cliente;
import java.time.LocalDateTime;
import java.util.UUID;
import org.springframework.util.Assert;

/** Hecho de dominio sobre un cliente que otros servicios necesitan conocer. Nunca incluye la contraseña. */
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

    public static EventoCliente de(TipoEventoCliente tipo, Cliente cliente, LocalDateTime fecha) {
        return new EventoCliente(UUID.randomUUID(), tipo, fecha, cliente.getClienteId(), cliente.getNombre(),
                cliente.getEstado());
    }
}
