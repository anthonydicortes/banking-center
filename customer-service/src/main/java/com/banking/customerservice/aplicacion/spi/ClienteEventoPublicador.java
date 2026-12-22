package com.banking.customerservice.aplicacion.spi;

import com.banking.customerservice.dominio.eventos.EventoCliente;

/** Puerto de salida: avisa a otros servicios de un cambio en un cliente. */
public interface ClienteEventoPublicador {

    /** Publica el evento; no espera la confirmación del broker. */
    void publicar(EventoCliente evento);
}
