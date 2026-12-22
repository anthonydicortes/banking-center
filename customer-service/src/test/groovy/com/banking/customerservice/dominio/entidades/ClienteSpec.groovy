package com.banking.customerservice.dominio.entidades

import java.time.LocalDate
import spock.lang.Specification

class ClienteSpec extends Specification {

    private Cliente conNacimiento(LocalDate fecha) {
        new Cliente(1L, 'Jose Lema', 'Masculino', fecha, '1700000001', 'Otavalo sn y principal',
                '098254785', '1234', true)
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

    def "rechaza un cliente con datos obligatorios inválidos"() {
        when:
        new Cliente(1L, nombre, genero, fecha, identificacion, direccion, telefono, contrasena, estado)

        then:
        def e = thrown(IllegalArgumentException)
        e.message == mensaje

        where:
        nombre | genero | fecha                          | identificacion | direccion | telefono | contrasena | estado || mensaje
        null   | 'M'    | LocalDate.of(1990, 1, 1)       | '1'            | 'd'       | 't'      | 'c'        | true   || 'El nombre es obligatorio'
        ' '    | 'M'    | LocalDate.of(1990, 1, 1)       | '1'            | 'd'       | 't'      | 'c'        | true   || 'El nombre es obligatorio'
        'n'    | ''     | LocalDate.of(1990, 1, 1)       | '1'            | 'd'       | 't'      | 'c'        | true   || 'El género es obligatorio'
        'n'    | 'M'    | null                           | '1'            | 'd'       | 't'      | 'c'        | true   || 'La fecha de nacimiento es obligatoria'
        'n'    | 'M'    | LocalDate.now().plusDays(1)    | '1'            | 'd'       | 't'      | 'c'        | true   || 'La fecha de nacimiento no puede ser futura'
        'n'    | 'M'    | LocalDate.of(1990, 1, 1)       | null           | 'd'       | 't'      | 'c'        | true   || 'La identificación es obligatoria'
        'n'    | 'M'    | LocalDate.of(1990, 1, 1)       | '1'            | ''        | 't'      | 'c'        | true   || 'La dirección es obligatoria'
        'n'    | 'M'    | LocalDate.of(1990, 1, 1)       | '1'            | 'd'       | null     | 'c'        | true   || 'El teléfono es obligatorio'
        'n'    | 'M'    | LocalDate.of(1990, 1, 1)       | '1'            | 'd'       | 't'      | ' '        | true   || 'La contraseña es obligatoria'
        'n'    | 'M'    | LocalDate.of(1990, 1, 1)       | '1'            | 'd'       | 't'      | 'c'        | null   || 'El estado es obligatorio'
    }

    def "acepta un cliente con todos los datos válidos y fecha de nacimiento de hoy"() {
        expect:
        new Cliente(null, 'n', 'M', LocalDate.now(), '1', 'd', 't', 'c', false).estado == false
    }
}
