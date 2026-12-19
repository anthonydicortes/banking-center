package com.banking.customerservice.infraestructura.persistencia

import java.time.LocalDate
import org.mapstruct.factory.Mappers
import spock.lang.Specification

class ClienteMapeadorSpec extends Specification {

    ClienteMapeador mapeador = Mappers.getMapper(ClienteMapeador)

    /** Las entidades JPA no tienen setters: se llenan por reflexión, como lo haría Hibernate. */
    private ClienteJpaEntity entidad() {
        def e = new ClienteJpaEntity()
        [id: 1L, nombre: 'Jose Lema', genero: 'Masculino', fechaNacimiento: LocalDate.of(1990, 5, 15),
         identificacion: '1700000001', direccion: 'Otavalo sn y principal', telefono: '098254785',
         clienteId: 'jose.lema', contrasena: '1234', estado: true].each { campo, valor ->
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
        cliente.clienteId == 'jose.lema'
        cliente.contrasena == '1234'
        cliente.estado
    }

    def "transforma una lista de entidades conservando el orden"() {
        expect:
        mapeador.aDominio([entidad(), entidad()])*.clienteId == ['jose.lema', 'jose.lema']
        mapeador.aDominio([]).isEmpty()
    }
}
