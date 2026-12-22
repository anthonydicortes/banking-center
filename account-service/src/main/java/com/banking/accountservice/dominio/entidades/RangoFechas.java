package com.banking.accountservice.dominio.entidades;

import com.banking.accountservice.dominio.excepciones.RangoFechasInvalidoException;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Rango de días, ambos extremos incluidos. */
public record RangoFechas(LocalDate inicio, LocalDate fin) {

    public RangoFechas {
        if (inicio == null || fin == null) {
            throw new RangoFechasInvalidoException("El rango de fechas es obligatorio");
        }
        if (inicio.isAfter(fin)) {
            throw new RangoFechasInvalidoException("La fecha inicial no puede ser posterior a la final");
        }
    }

    /** Primer instante del rango. */
    public LocalDateTime desde() {
        return inicio.atStartOfDay();
    }

    /** Primer instante posterior al rango (límite exclusivo), para incluir todo el último día. */
    public LocalDateTime hasta() {
        return fin.plusDays(1).atStartOfDay();
    }
}
