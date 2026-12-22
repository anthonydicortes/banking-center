package com.banking.accountservice.infraestructura.persistencia

import com.banking.accountservice.dominio.entidades.Cuenta
import com.banking.accountservice.dominio.entidades.TipoCuenta
import org.mapstruct.factory.Mappers
import spock.lang.Specification

class CuentaMapeadorSpec extends Specification {

    CuentaMapeador mapeador = Mappers.getMapper(CuentaMapeador)

    private CuentaJpaEntity entidad() {
        def e = new CuentaJpaEntity()
        e.id = 1L
        e.numeroCuenta = '478758'
        e.tipo = 'Ahorros'
        e.saldoInicial = new BigDecimal('2000.00')
        e.estado = true
        e.clienteId = 7L
        e
    }

    def "transforma la entidad JPA en una Cuenta de dominio con todos sus campos"() {
        when:
        def cuenta = mapeador.aDominio(entidad())

        then:
        cuenta.id() == 1L
        cuenta.numeroCuenta() == '478758'
        cuenta.tipo() == TipoCuenta.AHORROS
        cuenta.saldoInicial() == new BigDecimal('2000.00')
        cuenta.estado()
        cuenta.clienteId() == 7L
    }

    def "transforma una lista de entidades conservando el orden"() {
        expect:
        mapeador.aDominio([entidad(), entidad()])*.id() == [1L, 1L]
        mapeador.aDominio([]).isEmpty()
    }

    def "aEntidad copia todos los campos y guarda el tipo como etiqueta"() {
        given:
        def cuenta = new Cuenta(null, '225487', TipoCuenta.CORRIENTE, new BigDecimal('100'), true, 2L)

        when:
        def e = mapeador.aEntidad(cuenta)

        then:
        e.numeroCuenta == '225487'
        e.tipo == 'Corriente'
        e.saldoInicial == new BigDecimal('100.00')
        e.estado
        e.clienteId == 2L
    }

    def "actualizar sobrescribe los campos de la entidad existente"() {
        given:
        def existente = entidad()
        def cuenta = new Cuenta(1L, '999', TipoCuenta.CORRIENTE, new BigDecimal('5'), false, 9L)

        when:
        mapeador.actualizar(cuenta, existente)

        then:
        existente.id == 1L
        existente.numeroCuenta == '999'
        existente.tipo == 'Corriente'
        !existente.estado
        existente.clienteId == 9L
    }
}
