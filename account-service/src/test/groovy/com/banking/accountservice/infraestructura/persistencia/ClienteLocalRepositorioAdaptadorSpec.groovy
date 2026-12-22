package com.banking.accountservice.infraestructura.persistencia

import com.banking.accountservice.dominio.entidades.ClienteLocal
import java.time.LocalDateTime
import org.mapstruct.factory.Mappers
import spock.lang.Specification

class ClienteLocalRepositorioAdaptadorSpec extends Specification {

    ClienteLocalJpaRepositorio jpa = Mock()
    def adaptador = new ClienteLocalRepositorioAdaptador(jpa, Mappers.getMapper(ClienteLocalMapeador))
    def fecha = LocalDateTime.of(2026, 12, 22, 10, 0)

    def "guardar convierte a entidad, persiste y devuelve el dominio"() {
        when:
        def guardado = adaptador.guardar(new ClienteLocal(7L, 'Jose Lema', true, fecha))

        then:
        1 * jpa.save({ ClienteLocalJpaEntity e ->
            e.clienteId == 7L && e.nombre == 'Jose Lema' && e.estado && e.fechaEvento == fecha
        }) >> { ClienteLocalJpaEntity e -> e }
        guardado == new ClienteLocal(7L, 'Jose Lema', true, fecha)
    }

    def "buscarPorId convierte la entidad y devuelve vacío si no existe"() {
        given:
        def entidad = new ClienteLocalJpaEntity(clienteId: 7L, nombre: 'Jose Lema', estado: false, fechaEvento: fecha)
        jpa.findById(7L) >> Optional.of(entidad)
        jpa.findById(8L) >> Optional.empty()

        expect:
        adaptador.buscarPorId(7L).get() == new ClienteLocal(7L, 'Jose Lema', false, fecha)
        adaptador.buscarPorId(8L).isEmpty()
    }

    def "eliminar borra por id"() {
        when:
        adaptador.eliminar(7L)

        then:
        1 * jpa.deleteById(7L)
    }
}
