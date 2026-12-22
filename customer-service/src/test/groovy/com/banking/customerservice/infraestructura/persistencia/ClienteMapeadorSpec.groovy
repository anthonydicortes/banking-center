package com.banking.customerservice.infraestructura.persistencia

import com.banking.customerservice.dominio.entidades.Cliente
import java.time.LocalDate
import java.util.UUID
import org.mapstruct.factory.Mappers
import spock.lang.Specification

class ClienteMapeadorSpec extends Specification {

    ClienteMapeador mapeador = Mappers.getMapper(ClienteMapeador)

    /** Las entidades JPA no tienen setters: se llenan por reflexión, como lo haría Hibernate. */
    private ClienteJpaEntity entidad() {
        def e = new ClienteJpaEntity()
        [id: 1L, nombre: 'Jose Lema', genero: 'Masculino', fechaNacimiento: LocalDate.of(1990, 5, 15),
         identificacion: '1700000001', direccion: 'Otavalo sn y principal', telefono: '098254785',
         contrasena: '1234', estado: true].each { campo, valor ->
            def clase = ClienteJpaEntity
            def atributo = null
            while (atributo == null) {
                try { atributo = clase.getDeclaredField(campo) } catch (NoSuchFieldException ignorada) { clase = clase.superclass }
            }
            atributo.accessible = true
            atributo.set(e, valor)
        }
        e
    }

    def "transforma la entidad JPA en un Cliente de dominio con todos sus campos"() {
        when:
        def cliente = mapeador.aDominio(entidad())

        then:
        cliente.id == 1L
        cliente.nombre == 'Jose Lema'
        cliente.genero == 'Masculino'
        cliente.fechaNacimiento == LocalDate.of(1990, 5, 15)
        cliente.identificacion == '1700000001'
        cliente.direccion == 'Otavalo sn y principal'
        cliente.telefono == '098254785'
        cliente.clienteId == 1L
        cliente.contrasena == '1234'
        cliente.estado
    }

    def "transforma una lista de entidades conservando el orden"() {
        expect:
        mapeador.aDominio([entidad(), entidad()])*.clienteId == [1L, 1L]
        mapeador.aDominio([]).isEmpty()
    }

    def "aEntidad copia todos los campos"() {
        given:
        def cliente = new Cliente(null, 'Ana', 'Femenino', LocalDate.of(1995, 1, 2), '99', 'Calle 1', '300', 'pw', true)

        when:
        def e = mapeador.aEntidad(cliente)

        then:
        e.nombre == 'Ana'
        e.genero == 'Femenino'
        e.fechaNacimiento == LocalDate.of(1995, 1, 2)
        e.identificacion == '99'
        e.direccion == 'Calle 1'
        e.telefono == '300'
        e.contrasena == 'pw'
        e.estado
    }

    def "actualizar sobrescribe los campos de la entidad existente"() {
        given:
        def existente = entidad()
        def cliente = new Cliente(1L, 'Ana', 'Femenino', LocalDate.of(1995, 1, 2), '99', 'Calle 1', '300', 'pw', false)

        when:
        mapeador.actualizar(cliente, existente)

        then:
        existente.id == 1L
        existente.nombre == 'Ana'
        existente.contrasena == 'pw'
        !existente.estado
    }
}
