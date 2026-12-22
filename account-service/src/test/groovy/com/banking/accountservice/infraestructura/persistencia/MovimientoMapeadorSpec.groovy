package com.banking.accountservice.infraestructura.persistencia

import com.banking.accountservice.dominio.entidades.Movimiento
import com.banking.accountservice.dominio.entidades.TipoMovimiento
import java.time.LocalDateTime
import org.mapstruct.factory.Mappers
import spock.lang.Specification

class MovimientoMapeadorSpec extends Specification {

    MovimientoMapeador mapeador = Mappers.getMapper(MovimientoMapeador)
    static final CLAVE = UUID.fromString('53f79c18-009f-5dab-8e98-ba44a73d568b')
    static final FECHA = LocalDateTime.of(2022, 2, 10, 9, 30)

    def "transforma la entidad JPA en un Movimiento de dominio"() {
        given:
        def e = new MovimientoJpaEntity(id: 1L, cuentaId: 2L, fecha: FECHA, tipo: 'Deposito',
                valor: new BigDecimal('600.00'), saldo: new BigDecimal('700.00'), claveIdempotencia: CLAVE, reversaDe: 5L)

        when:
        def m = mapeador.aDominio(e)

        then:
        m.id() == 1L
        m.cuentaId() == 2L
        m.fecha() == FECHA
        m.tipo() == TipoMovimiento.DEPOSITO
        m.valor() == new BigDecimal('600.00')
        m.saldo() == new BigDecimal('700.00')
        m.claveIdempotencia() == CLAVE
        m.reversaDe() == 5L
    }

    def "aEntidad copia los campos y guarda el tipo como etiqueta"() {
        given:
        def m = new Movimiento(null, 2L, FECHA, TipoMovimiento.RETIRO, new BigDecimal('-540'), BigDecimal.ZERO, CLAVE, null)

        when:
        def e = mapeador.aEntidad(m)

        then:
        e.cuentaId == 2L
        e.tipo == 'Retiro'
        e.valor == new BigDecimal('-540.00')
        e.saldo == new BigDecimal('0.00')
        e.claveIdempotencia == CLAVE
    }
}
