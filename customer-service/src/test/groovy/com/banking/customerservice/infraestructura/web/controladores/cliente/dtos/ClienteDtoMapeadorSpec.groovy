package com.banking.customerservice.infraestructura.web.controladores.cliente.dtos

import com.banking.customerservice.dominio.entidades.Cliente
import java.time.LocalDate
import org.mapstruct.factory.Mappers
import spock.lang.Specification

class ClienteDtoMapeadorSpec extends Specification {

    ClienteDtoMapeador mapeador = Mappers.getMapper(ClienteDtoMapeador)

    Cliente jose = new Cliente(1L, 'Jose Lema', 'Masculino', LocalDate.now().minusYears(30), '1700000001',
            'Otavalo sn y principal', '098254785', '1234', true)

    def "convierte el Cliente en su DTO con la edad calculada y sin contraseña"() {
        when:
        def dto = mapeador.aDto(jose)

        then:
        dto.clienteId() == 1L
        dto.nombre() == 'Jose Lema'
        dto.edad() == 30
        dto.fechaNacimiento() == jose.fechaNacimiento
        dto.estado()
        !dto.class.recordComponents*.name.contains('contrasena')
    }

    def "convierte una lista de clientes"() {
        expect:
        mapeador.aDto([jose])*.clienteId() == [1L]
        mapeador.aDto([]).isEmpty()
    }

    def "convierte la solicitud en Cliente con todos los campos, sin id y con estado primitivo"() {
        given:
        def solicitud = new ClienteSolicitudDto('Ana', 'Femenino', LocalDate.of(1995, 1, 2), '1700000002', 'Quito',
                '0999', 'clave', Boolean.FALSE)

        when:
        def cliente = mapeador.aDominio(solicitud)

        then:
        cliente.id == null
        cliente.nombre == 'Ana'
        cliente.genero == 'Femenino'
        cliente.fechaNacimiento == LocalDate.of(1995, 1, 2)
        cliente.identificacion == '1700000002'
        cliente.direccion == 'Quito'
        cliente.telefono == '0999'
        cliente.clienteId == null
        cliente.contrasena == 'clave'
        cliente.estado == false
    }
}
