package com.banking.accountservice.dominio.entidades

import com.banking.accountservice.dominio.excepciones.RangoFechasInvalidoException
import java.time.LocalDate
import java.time.LocalDateTime
import spock.lang.Specification

class RangoFechasSpec extends Specification {

    def "incluye todo el último día: desde es el inicio del primer día y hasta el inicio del día siguiente al último"() {
        given:
        def rango = new RangoFechas(LocalDate.of(2022, 2, 1), LocalDate.of(2022, 2, 28))

        expect:
        rango.desde() == LocalDateTime.of(2022, 2, 1, 0, 0)
        rango.hasta() == LocalDateTime.of(2022, 3, 1, 0, 0)
    }

    def "un solo día es un rango válido"() {
        expect:
        new RangoFechas(LocalDate.of(2022, 2, 10), LocalDate.of(2022, 2, 10)).hasta() == LocalDateTime.of(2022, 2, 11, 0, 0)
    }

    def "rechaza fechas ausentes o un inicio posterior al fin"() {
        when:
        new RangoFechas(inicio, fin)

        then:
        thrown(RangoFechasInvalidoException)

        where:
        inicio                   | fin
        null                     | LocalDate.of(2022, 2, 1)
        LocalDate.of(2022, 2, 1) | null
        LocalDate.of(2022, 2, 2) | LocalDate.of(2022, 2, 1)
    }
}
