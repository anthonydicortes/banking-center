package com.banking.accountservice.dominio.excepciones;

/** El movimiento no admite corrección (ya fue corregido o es un reverso). */
public class MovimientoNoCorregibleException extends RuntimeException {

    public MovimientoNoCorregibleException(String mensaje) {
        super(mensaje);
    }
}
