package com.banking.customerservice.dominio.eventos

import com.banking.customerservice.dominio.entidades.Cliente
import java.time.LocalDate
import java.time.LocalDateTime
import spock.lang.Specification

class EventoClienteSpec extends Specification {

    def "CU-07: el evento se arma desde el cliente y no lleva la contraseña"() {
        given:
        def cliente = new Cliente(7L, 'Jose Lema', 'Masculino', LocalDate.of(1990, 5, 15), '1700000001', 'Otavalo',
                '098254785', 'secreta', true)

        when:
        def evento = EventoCliente.de(TipoEventoCliente.CREADO, cliente, LocalDateTime.of(2026, 12, 22, 10, 0))

        then:
        evento.clienteId() == 7L
        evento.nombre() == 'Jose Lema'
        evento.estado()
        evento.idEvento() != null
        !EventoCliente.declaredFields*.name.contains('contrasena')
    }

    def "rechaza eventos con datos obligatorios ausentes"() {
        when:
        new EventoCliente(id, tipo, fecha, clienteId, nombre, estado)

        then:
        thrown(IllegalArgumentException)

        where:
        id               | tipo                      | fecha                | clienteId | nombre | estado
        null             | TipoEventoCliente.CREADO  | LocalDateTime.now()  | 1L        | 'n'    | true
        UUID.randomUUID()| null                      | LocalDateTime.now()  | 1L        | 'n'    | true
        UUID.randomUUID()| TipoEventoCliente.CREADO  | null                 | 1L        | 'n'    | true
        UUID.randomUUID()| TipoEventoCliente.CREADO  | LocalDateTime.now()  | null      | 'n'    | true
        UUID.randomUUID()| TipoEventoCliente.CREADO  | LocalDateTime.now()  | 1L        | ' '    | true
        UUID.randomUUID()| TipoEventoCliente.CREADO  | LocalDateTime.now()  | 1L        | 'n'    | null
    }
}
