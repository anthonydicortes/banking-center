package com.banking.customerservice.infraestructura.web.controladores.cliente.dtos

import com.banking.customerservice.dominio.entidades.Cliente
import java.time.LocalDate
import org.mapstruct.factory.Mappers
import spock.lang.Specification

class ClienteDtoMapeadorSpec extends Specification {

    ClienteDtoMapeador mapeador = Mappers.getMapper(ClienteDtoMapeador)

    Cliente jose = new Cliente(1L, 'Jose Lema', 'Masculino', LocalDate.now().minusYears(30), '1700000001',
            'Otavalo sn y principal', '098254785', 'jose.lema', '1234', true)

    def "convierte el Cliente en su DTO con la edad calculada y sin contraseña"() {
        when:
        def dto = mapeador.aDto(jose)

        then:
        dto.id() == 1L
        dto.nombre() == 'Jose Lema'
        dto.edad() == 30
        dto.fechaNacimiento() == jose.fechaNacimiento
        dto.clienteId() == 'jose.lema'
        dto.estado()
        !dto.class.recordComponents*.name.contains('contrasena')
    }

    def "convierte una lista de clientes"() {
        expect:
        mapeador.aDto([jose])*.clienteId() == ['jose.lema']
        mapeador.aDto([]).isEmpty()
    }
}
