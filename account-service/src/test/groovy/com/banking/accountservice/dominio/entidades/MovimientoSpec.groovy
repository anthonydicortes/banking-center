package com.banking.accountservice.dominio.entidades

import com.banking.accountservice.dominio.excepciones.MovimientoNoCorregibleException
import com.banking.accountservice.dominio.excepciones.SaldoNoDisponibleException
import java.time.LocalDateTime
import spock.lang.Specification

class MovimientoSpec extends Specification {

    static final FECHA = LocalDateTime.of(2022, 2, 10, 9, 30)
    static final CLAVE = UUID.fromString('53f79c18-009f-5dab-8e98-ba44a73d568b')

    def "un movimiento válido normaliza valor y saldo a escala 2"() {
        when:
        def m = new Movimiento(null, 1L, FECHA, TipoMovimiento.RETIRO, new BigDecimal('-575'), new BigDecimal('1425'), CLAVE, null)

        then:
        m.valor() == new BigDecimal('-575.00')
        m.saldo() == new BigDecimal('1425.00')
        m.tipo().etiqueta == 'Retiro'
    }

    def "las invariantes rechazan datos inválidos"() {
        when:
        new Movimiento(null, cuentaId, fecha, tipo, valor, saldo, clave, null)

        then:
        thrown(IllegalArgumentException)

        where:
        cuentaId | fecha | tipo                    | valor           | saldo           | clave
        null     | FECHA | TipoMovimiento.DEPOSITO | BigDecimal.TEN  | BigDecimal.TEN  | CLAVE
        1L       | null  | TipoMovimiento.DEPOSITO | BigDecimal.TEN  | BigDecimal.TEN  | CLAVE
        1L       | FECHA | null                    | BigDecimal.TEN  | BigDecimal.TEN  | CLAVE
        1L       | FECHA | TipoMovimiento.DEPOSITO | null            | BigDecimal.TEN  | CLAVE
        1L       | FECHA | TipoMovimiento.DEPOSITO | BigDecimal.TEN  | null            | CLAVE
        1L       | FECHA | TipoMovimiento.DEPOSITO | BigDecimal.TEN  | BigDecimal.TEN  | null
        1L       | FECHA | TipoMovimiento.DEPOSITO | BigDecimal.ZERO | BigDecimal.TEN  | CLAVE
        1L       | FECHA | TipoMovimiento.RETIRO   | BigDecimal.TEN  | BigDecimal.TEN  | CLAVE
        1L       | FECHA | TipoMovimiento.DEPOSITO | -BigDecimal.TEN | BigDecimal.TEN  | CLAVE
        1L       | FECHA | TipoMovimiento.DEPOSITO | BigDecimal.TEN  | -BigDecimal.ONE | CLAVE
    }

    def "F2: registrar deduce el tipo por el signo y calcula el saldo"() {
        when:
        def m = Movimiento.registrar(1L, new BigDecimal(anterior), new BigDecimal(valor), FECHA, CLAVE)

        then:
        m.tipo() == tipoEsperado
        m.valor() == new BigDecimal(valor).setScale(2)
        m.saldo() == new BigDecimal(saldoEsperado)
        m.id() == null
        m.reversaDe() == null

        where:
        anterior | valor  || tipoEsperado            | saldoEsperado
        '2000'   | '-575' || TipoMovimiento.RETIRO   | '1425.00'
        '100'    | '600'  || TipoMovimiento.DEPOSITO | '700.00'
        '0'      | '150'  || TipoMovimiento.DEPOSITO | '150.00'
        '540'    | '-540' || TipoMovimiento.RETIRO   | '0.00'
    }

    def "F3: un retiro mayor al saldo falla con 'Saldo no disponible'"() {
        when:
        Movimiento.registrar(1L, new BigDecimal('100'), new BigDecimal('-100.01'), FECHA, CLAVE)

        then:
        def e = thrown(SaldoNoDisponibleException)
        e.message == 'Saldo no disponible'
    }

    def "registrar rechaza un valor cero"() {
        when:
        Movimiento.registrar(1L, BigDecimal.TEN, BigDecimal.ZERO, FECHA, CLAVE)

        then:
        thrown(IllegalArgumentException)
    }

    def "CU-M4: reversar genera el movimiento contrario que apunta al original"() {
        given:
        def original = new Movimiento(7L, 1L, FECHA, TipoMovimiento.RETIRO, new BigDecimal('-575'),
                new BigDecimal('1425'), CLAVE, null)
        def otraClave = UUID.randomUUID()

        when:
        def reverso = original.reversar(new BigDecimal('1425'), FECHA, otraClave)

        then:
        reverso.tipo() == TipoMovimiento.DEPOSITO
        reverso.valor() == new BigDecimal('575.00')
        reverso.saldo() == new BigDecimal('2000.00')
        reverso.reversaDe() == 7L
        reverso.claveIdempotencia() == otraClave
    }

    def "CU-M4: reversar un depósito sin saldo suficiente falla con 'Saldo no disponible'"() {
        given:
        def original = new Movimiento(7L, 1L, FECHA, TipoMovimiento.DEPOSITO, new BigDecimal('600'),
                new BigDecimal('700'), CLAVE, null)

        when:
        original.reversar(new BigDecimal('100'), FECHA, UUID.randomUUID())

        then:
        thrown(SaldoNoDisponibleException)
    }

    def "CU-M4: un movimiento de reverso no se puede corregir"() {
        given:
        def reverso = new Movimiento(8L, 1L, FECHA, TipoMovimiento.DEPOSITO, new BigDecimal('575'),
                new BigDecimal('2000'), CLAVE, 7L)

        when:
        reverso.reversar(new BigDecimal('2000'), FECHA, UUID.randomUUID())

        then:
        def e = thrown(MovimientoNoCorregibleException)
        e.message == 'Un movimiento de reverso no se puede corregir'
    }

    def "la clave derivada es determinista y distinta a la base"() {
        expect:
        Movimiento.claveDerivada(CLAVE, 'reverso') == Movimiento.claveDerivada(CLAVE, 'reverso')
        Movimiento.claveDerivada(CLAVE, 'reverso') != CLAVE
        Movimiento.claveDerivada(CLAVE, 'reverso') != Movimiento.claveDerivada(CLAVE, 'otro')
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
