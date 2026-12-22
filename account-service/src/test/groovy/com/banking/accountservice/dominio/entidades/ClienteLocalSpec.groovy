package com.banking.accountservice.dominio.entidades

import java.time.LocalDateTime
import spock.lang.Specification

class ClienteLocalSpec extends Specification {

    def "rechaza datos obligatorios ausentes"() {
        when:
        new ClienteLocal(id, nombre, estado, fecha)

        then:
        thrown(IllegalArgumentException)

        where:
        id | nombre | estado | fecha
        null | 'n'  | true   | LocalDateTime.now()
        1L   | ' '  | true   | LocalDateTime.now()
        1L   | 'n'  | null   | LocalDateTime.now()
        1L   | 'n'  | true   | null
    }

    def "superaA es verdadero solo si su evento es estrictamente más reciente"() {
        given:
        def cliente = new ClienteLocal(1L, 'n', true, LocalDateTime.of(2026, 12, 22, 10, 0))

        expect:
        cliente.superaA(otro) == esperado

        where:
        otro                                  || esperado
        LocalDateTime.of(2026, 12, 22, 9, 59) || true
        LocalDateTime.of(2026, 12, 22, 10, 0) || false
        LocalDateTime.of(2026, 12, 22, 10, 1) || false
    }
}
