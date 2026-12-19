package com.banking.customerservice.dominio.entidades

import java.time.LocalDate
import spock.lang.Specification

class ClienteSpec extends Specification {

    private Cliente conNacimiento(LocalDate fecha) {
        new Cliente(1L, 'Jose Lema', 'Masculino', fecha, '1700000001', 'Otavalo sn y principal',
                '098254785', 'jose.lema', '1234', true)
    }

    def "la edad se calcula en años cumplidos desde la fecha de nacimiento"() {
        expect:
        conNacimiento(nacimiento).edad == esperada

        where:
        nacimiento                                   || esperada
        LocalDate.now().minusYears(30)               || 30
        LocalDate.now().minusYears(30).plusDays(1)   || 29
        LocalDate.now().minusYears(30).minusDays(1)  || 30
        LocalDate.now()                              || 0
    }

    def "un Cliente es una Persona y conserva su fecha de nacimiento"() {
        when:
        def cliente = conNacimiento(LocalDate.of(1990, 5, 15))

        then:
        cliente instanceof Persona
        cliente.fechaNacimiento == LocalDate.of(1990, 5, 15)
    }
}
