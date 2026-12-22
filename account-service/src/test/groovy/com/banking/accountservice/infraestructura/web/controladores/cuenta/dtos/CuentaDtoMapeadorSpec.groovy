package com.banking.accountservice.infraestructura.web.controladores.cuenta.dtos

import com.banking.accountservice.dominio.entidades.Cuenta
import com.banking.accountservice.dominio.entidades.TipoCuenta
import org.mapstruct.factory.Mappers
import spock.lang.Specification

class CuentaDtoMapeadorSpec extends Specification {

    CuentaDtoMapeador mapeador = Mappers.getMapper(CuentaDtoMapeador)

    Cuenta cuenta = new Cuenta(1L, '478758', TipoCuenta.AHORROS, 2000G, true, 10L)

    def "convierte la Cuenta en su DTO con el tipo como etiqueta"() {
        when:
        def dto = mapeador.aDto(cuenta)

        then:
        dto.id() == 1L
        dto.numeroCuenta() == '478758'
        dto.tipo() == 'Ahorros'
        dto.saldoInicial() == 2000G
        dto.estado()
        dto.clienteId() == 10L
    }

    def "convierte una lista de cuentas"() {
        expect:
        mapeador.aDto([cuenta])*.id() == [1L]
        mapeador.aDto([]).isEmpty()
    }

    def "convierte la solicitud en Cuenta sin id, con el tipo del dominio y estado primitivo"() {
        given:
        def solicitud = new CuentaSolicitudDto('585545', tipo, 1000G, Boolean.FALSE, 7L)

        when:
        def resultado = mapeador.aDominio(solicitud)

        then:
        resultado.id() == null
        resultado.numeroCuenta() == '585545'
        resultado.tipo() == esperado
        resultado.saldoInicial() == 1000G
        !resultado.estado()
        resultado.clienteId() == 7L

        where:
        tipo        || esperado
        'Ahorros'   || TipoCuenta.AHORROS
        'Corriente' || TipoCuenta.CORRIENTE
    }
}
