package com.banking.accountservice.dominio.entidades;

import java.util.Arrays;

/** Tipo de cuenta bancaria, con la etiqueta que viaja por la API. */
public enum TipoCuenta {
    AHORROS("Ahorros"),
    CORRIENTE("Corriente");

    private final String etiqueta;

    TipoCuenta(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    /** Devuelve el tipo cuya etiqueta es exactamente {@code etiqueta}; falla con IllegalArgumentException si no existe. */
    public static TipoCuenta desdeEtiqueta(String etiqueta) {
        return Arrays.stream(values())
                .filter(tipo -> tipo.etiqueta.equals(etiqueta))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Tipo de cuenta inválido: " + etiqueta));
    }
}
