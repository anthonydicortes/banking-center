package com.banking.accountservice.dominio.eventos

import java.time.LocalDateTime
import spock.lang.Specification

class EventoClienteSpec extends Specification {

    def "rechaza eventos con datos obligatorios ausentes"() {
        when:
        new EventoCliente(id, tipo, fecha, clienteId, nombre, estado)

        then:
        thrown(IllegalArgumentException)

        where:
        id                | tipo                     | fecha               | clienteId | nombre | estado
        null              | TipoEventoCliente.CREADO | LocalDateTime.now() | 1L        | 'n'    | true
        UUID.randomUUID() | null                     | LocalDateTime.now() | 1L        | 'n'    | true
        UUID.randomUUID() | TipoEventoCliente.CREADO | null                | 1L        | 'n'    | true
        UUID.randomUUID() | TipoEventoCliente.CREADO | LocalDateTime.now() | null      | 'n'    | true
        UUID.randomUUID() | TipoEventoCliente.CREADO | LocalDateTime.now() | 1L        | ''     | true
        UUID.randomUUID() | TipoEventoCliente.CREADO | LocalDateTime.now() | 1L        | 'n'    | null
    }
}
