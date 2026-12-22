package com.banking.accountservice.aplicacion.api;

import com.banking.accountservice.dominio.entidades.Cuenta;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Casos de uso de cuentas. */
public interface CuentaServicio {

    CompletableFuture<List<Cuenta>> listar();

    /** Falla con {@code CuentaNoEncontradaException} si la cuenta no existe. */
    CompletableFuture<Cuenta> consultarPorId(Long id);

    /**
     * Crea la cuenta. Si ya existe una con el mismo número de cuenta devuelve esa cuenta con {@code creada=false}
     * y no crea otra.
     */
    CompletableFuture<ResultadoCreacion> crear(Cuenta nueva);

    /**
     * Reemplaza todos los datos de la cuenta {@code id} con los de {@code datos} (su id se ignora).
     * Falla con {@code CuentaNoEncontradaException} o {@code CuentaDuplicadaException}.
     */
    CompletableFuture<Cuenta> actualizar(Long id, Cuenta datos);

    /** Elimina físicamente la cuenta. Falla con {@code CuentaNoEncontradaException} si no existe. */
    CompletableFuture<Void> eliminar(Long id);
}
