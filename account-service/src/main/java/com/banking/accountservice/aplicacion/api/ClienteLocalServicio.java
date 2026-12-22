package com.banking.accountservice.aplicacion.api;

import com.banking.accountservice.dominio.eventos.EventoCliente;
import java.util.concurrent.CompletableFuture;

/** Mantiene la copia local de clientes a partir de los eventos de customer-service. */
public interface ClienteLocalServicio {

    /**
     * Aplica el evento de forma idempotente: CREADO y ACTUALIZADO reemplazan la copia, ELIMINADO la borra, y un evento
     * más viejo que el último aplicado se ignora. Repetir el mismo evento no cambia el resultado.
     */
    CompletableFuture<Void> aplicar(EventoCliente evento);
}
