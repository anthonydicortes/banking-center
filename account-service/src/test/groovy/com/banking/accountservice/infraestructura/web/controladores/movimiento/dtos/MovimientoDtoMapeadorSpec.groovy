package com.banking.accountservice.infraestructura.web.controladores.movimiento.dtos

import com.banking.accountservice.aplicacion.api.MovimientoDetalle
import com.banking.accountservice.dominio.entidades.Movimiento
import com.banking.accountservice.dominio.entidades.TipoMovimiento
import java.time.LocalDateTime
import org.mapstruct.factory.Mappers
import spock.lang.Specification

class MovimientoDtoMapeadorSpec extends Specification {

    MovimientoDtoMapeador mapeador = Mappers.getMapper(MovimientoDtoMapeador)

    def "aDto copia los campos del movimiento y el número de cuenta, con el tipo como etiqueta"() {
        given:
        def fecha = LocalDateTime.of(2022, 2, 10, 14, 30)
        def movimiento = new Movimiento(10L, 1L, fecha, TipoMovimiento.DEPOSITO, new BigDecimal('600'),
                new BigDecimal('700'), UUID.randomUUID(), 9L)

        when:
        def dto = mapeador.aDto(new MovimientoDetalle(movimiento, '225487'))

        then:
        dto.id() == 10L
        dto.cuentaId() == 1L
        dto.numeroCuenta() == '225487'
        dto.fecha() == fecha
        dto.tipo() == 'Deposito'
        dto.valor() == new BigDecimal('600.00')
        dto.saldo() == new BigDecimal('700.00')
        dto.reversaDe() == 9L
    }

    def "aDto de una lista vacía devuelve una lista vacía"() {
        expect:
        mapeador.aDto([]).isEmpty()
    }
}
