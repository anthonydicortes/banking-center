package com.banking.accountservice.aplicacion.spi;

import com.banking.accountservice.dominio.entidades.Movimiento;
import java.util.UUID;

public interface MovimientoRepositorio {

    boolean existePorClaveIdempotencia(UUID claveIdempotencia);

    /** Inserta un movimiento nuevo. Lanza MovimientoDuplicadoException si su clave de idempotencia ya existe. */
    Movimiento crear(Movimiento nuevo);
}
