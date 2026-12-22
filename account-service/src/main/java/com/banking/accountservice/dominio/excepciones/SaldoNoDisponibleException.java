package com.banking.accountservice.dominio.excepciones;

/** El saldo disponible de la cuenta no alcanza para el movimiento. */
public class SaldoNoDisponibleException extends RuntimeException {

    public SaldoNoDisponibleException() {
        super("Saldo no disponible");
    }
}
