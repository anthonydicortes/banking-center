package com.banking.accountservice.dominio.entidades;

import java.util.Arrays;

/** Tipo de movimiento de una cuenta, con la etiqueta que se guarda y viaja por la API. */
public enum TipoMovimiento {
    DEPOSITO("Deposito"),
    RETIRO("Retiro");

    private final String etiqueta;

    TipoMovimiento(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    /** Devuelve el tipo cuya etiqueta es exactamente {@code etiqueta}; falla con IllegalArgumentException si no existe. */
    public static TipoMovimiento desdeEtiqueta(String etiqueta) {
        return Arrays.stream(values())
                .filter(tipo -> tipo.etiqueta.equals(etiqueta))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Tipo de movimiento inválido: " + etiqueta));
    }
}
