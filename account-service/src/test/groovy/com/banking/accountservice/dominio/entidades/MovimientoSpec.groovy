package com.banking.accountservice.dominio.entidades

import java.time.LocalDateTime
import spock.lang.Specification

class MovimientoSpec extends Specification {

    static final FECHA = LocalDateTime.of(2022, 2, 10, 9, 30)
    static final CLAVE = UUID.fromString('53f79c18-009f-5dab-8e98-ba44a73d568b')

    def "un movimiento válido normaliza valor y saldo a escala 2"() {
        when:
        def m = new Movimiento(null, 1L, FECHA, TipoMovimiento.RETIRO, new BigDecimal('-575'), new BigDecimal('1425'), CLAVE)

        then:
        m.valor() == new BigDecimal('-575.00')
        m.saldo() == new BigDecimal('1425.00')
        m.tipo().etiqueta == 'Retiro'
    }

    def "las invariantes rechazan datos obligatorios nulos"() {
        when:
        new Movimiento(null, cuentaId, fecha, tipo, valor, saldo, clave)

        then:
        thrown(IllegalArgumentException)

        where:
        cuentaId | fecha | tipo                    | valor      | saldo      | clave
        null     | FECHA | TipoMovimiento.DEPOSITO | BigDecimal.TEN | BigDecimal.TEN | CLAVE
        1L       | null  | TipoMovimiento.DEPOSITO | BigDecimal.TEN | BigDecimal.TEN | CLAVE
        1L       | FECHA | null                    | BigDecimal.TEN | BigDecimal.TEN | CLAVE
        1L       | FECHA | TipoMovimiento.DEPOSITO | null       | BigDecimal.TEN | CLAVE
        1L       | FECHA | TipoMovimiento.DEPOSITO | BigDecimal.TEN | null       | CLAVE
        1L       | FECHA | TipoMovimiento.DEPOSITO | BigDecimal.TEN | BigDecimal.TEN | null
    }

    def "la clave del saldo inicial es un UUID v5 determinista por número de cuenta"() {
        expect:
        Movimiento.claveSaldoInicial('478758') == CLAVE
        Movimiento.claveSaldoInicial('478758') == Movimiento.claveSaldoInicial('478758')
        Movimiento.claveSaldoInicial('478758') != Movimiento.claveSaldoInicial('225487')
        Movimiento.claveSaldoInicial('478758').version() == 5
    }

    def "el movimiento de saldo inicial es un depósito por el saldo inicial de la cuenta"() {
        given:
        def cuenta = new Cuenta(9L, '478758', TipoCuenta.AHORROS, new BigDecimal('2000'), true, 1L)

        when:
        def m = Movimiento.saldoInicial(cuenta, FECHA)

        then:
        m.cuentaId() == 9L
        m.tipo() == TipoMovimiento.DEPOSITO
        m.valor() == new BigDecimal('2000.00')
        m.saldo() == new BigDecimal('2000.00')
        m.fecha() == FECHA
        m.claveIdempotencia() == CLAVE
    }

    def "desdeEtiqueta rechaza un tipo desconocido"() {
        when:
        TipoMovimiento.desdeEtiqueta('Transferencia')

        then:
        thrown(IllegalArgumentException)
        TipoMovimiento.desdeEtiqueta('Deposito') == TipoMovimiento.DEPOSITO
    }
}
