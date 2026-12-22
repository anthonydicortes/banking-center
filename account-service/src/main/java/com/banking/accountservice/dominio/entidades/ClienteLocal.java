package com.banking.accountservice.dominio.entidades;

import java.time.LocalDateTime;
import org.springframework.util.Assert;

/** Copia local de lo único que account-service necesita de un cliente; la fuente de verdad es customer-service. */
public record ClienteLocal(Long clienteId, String nombre, Boolean estado, LocalDateTime fechaEvento) {

    public ClienteLocal {
        Assert.notNull(clienteId, "El id del cliente es obligatorio");
        Assert.hasText(nombre, "El nombre del cliente es obligatorio");
        Assert.notNull(estado, "El estado del cliente es obligatorio");
        Assert.notNull(fechaEvento, "La fecha del evento es obligatoria");
    }

    /** Un evento más viejo que el último aplicado ya está superado y no debe tocar la copia. */
    public boolean superaA(LocalDateTime fechaOtroEvento) {
        return fechaEvento.isAfter(fechaOtroEvento);
    }
}
