package com.banking.accountservice.dominio.entidades

import spock.lang.Specification

class CuentaSpec extends Specification {

    def "una cuenta válida conserva sus datos y normaliza el saldo a escala 2"() {
        when:
        def cuenta = new Cuenta(null, '478758', TipoCuenta.AHORROS, new BigDecimal('2000'), true, 1L)

        then:
        cuenta.numeroCuenta() == '478758'
        cuenta.tipo() == TipoCuenta.AHORROS
        cuenta.saldoInicial() == new BigDecimal('2000.00')
        cuenta.saldoInicial().scale() == 2
        cuenta.estado()
        cuenta.clienteId() == 1L
    }

    def "el saldo se redondea HALF_UP a dos decimales"() {
        expect:
        new Cuenta(null, '1', TipoCuenta.CORRIENTE, new BigDecimal(saldo), true, 1L).saldoInicial() == new BigDecimal(esperado)

        where:
        saldo    || esperado
        '10.005' || '10.01'
        '10.004' || '10.00'
        '0'      || '0.00'
    }

    def "las invariantes rechazan datos inválidos"() {
        when:
        new Cuenta(null, numero, tipo, saldo, true, clienteId)

        then:
        thrown(IllegalArgumentException)

        where:
        numero   | tipo                  | saldo                 | clienteId
        null     | TipoCuenta.AHORROS    | BigDecimal.TEN        | 1L
        ''       | TipoCuenta.AHORROS    | BigDecimal.TEN        | 1L
        '   '    | TipoCuenta.AHORROS    | BigDecimal.TEN        | 1L
        '478758' | null                  | BigDecimal.TEN        | 1L
        '478758' | TipoCuenta.CORRIENTE  | null                  | 1L
        '478758' | TipoCuenta.CORRIENTE  | new BigDecimal('-1')  | 1L
        '478758' | TipoCuenta.CORRIENTE  | BigDecimal.TEN        | null
    }

    def "TipoCuenta se resuelve desde su etiqueta"() {
        expect:
        TipoCuenta.desdeEtiqueta(etiqueta) == tipo
        tipo.etiqueta == etiqueta

        where:
        etiqueta    || tipo
        'Ahorros'   || TipoCuenta.AHORROS
        'Corriente' || TipoCuenta.CORRIENTE
    }

    def "una etiqueta desconocida falla con IllegalArgumentException"() {
        when:
        TipoCuenta.desdeEtiqueta(etiqueta)

        then:
        thrown(IllegalArgumentException)

        where:
        etiqueta << ['ahorros', 'Nomina', '', null]
    }
}
