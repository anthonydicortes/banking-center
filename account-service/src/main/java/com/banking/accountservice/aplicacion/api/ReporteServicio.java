package com.banking.accountservice.aplicacion.api;

import com.banking.accountservice.dominio.entidades.RangoFechas;
import java.util.concurrent.CompletableFuture;

/** Casos de uso de reportes. */
public interface ReporteServicio {

    /**
     * Estado de cuenta del cliente en el rango. El saldo disponible es el saldo del último movimiento de cada cuenta
     * (o su saldo inicial si no tiene). Falla con {@code ClienteNoEncontradoException} si el cliente no existe.
     */
    CompletableFuture<ReporteEstadoCuenta> estadoDeCuenta(Long clienteId, RangoFechas rango);
}
