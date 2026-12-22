package com.banking.customerservice.infraestructura.persistencia

import com.banking.customerservice.dominio.entidades.Cliente
import com.banking.customerservice.dominio.excepciones.ClienteDuplicadoException
import com.banking.customerservice.dominio.excepciones.ClienteNoEncontradoException
import java.time.LocalDate
import org.mapstruct.factory.Mappers
import org.springframework.dao.DataIntegrityViolationException
import spock.lang.Specification

class ClienteRepositorioAdaptadorSpec extends Specification {

    ClienteJpaRepositorio jpa = Mock()
    ClienteMapeador mapeador = Mappers.getMapper(ClienteMapeador)
    ClienteRepositorioAdaptador adaptador = new ClienteRepositorioAdaptador(jpa, mapeador)

    Cliente cliente = new Cliente(5L, 'Ana', 'Femenino', LocalDate.of(1995, 1, 2), '99', 'Calle 1', '300', 'pw', true)

    ClienteJpaEntity guardada() {
        def e = new ClienteJpaEntity()
        [id: 5L, nombre: 'Ana', genero: 'Femenino', fechaNacimiento: LocalDate.of(1995, 1, 2), identificacion: '99',
         direccion: 'Calle 1', telefono: '300', contrasena: 'pw', estado: true].each { campo, valor ->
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

    def "crear guarda el cliente"() {
        when:
        def creado = adaptador.crear(cliente)

        then:
        1 * jpa.saveAndFlush({ ClienteJpaEntity e -> e.nombre == 'Ana' }) >> guardada()
        creado.nombre == 'Ana'
    }

    def "crear traduce la violacion de integridad a ClienteDuplicadoException"() {
        given:
        jpa.saveAndFlush(_) >> { throw new DataIntegrityViolationException('duplicado') }

        when:
        adaptador.crear(cliente)

        then:
        thrown(ClienteDuplicadoException)
    }

    def "buscarPorIdentificacion devuelve el cliente guardado"() {
        given:
        jpa.findByIdentificacion('99') >> Optional.of(guardada())

        expect:
        adaptador.buscarPorIdentificacion('99').get().nombre == 'Ana'
    }

    def "buscarPorIdentificacion devuelve vacío si no existe"() {
        given:
        jpa.findByIdentificacion(_) >> Optional.empty()

        expect:
        adaptador.buscarPorIdentificacion('00').isEmpty()
    }

    def "actualizar de un id inexistente lanza ClienteNoEncontradoException"() {
        given:
        jpa.findById(5L) >> Optional.empty()

        when:
        adaptador.actualizar(cliente)

        then:
        thrown(ClienteNoEncontradoException)
    }

    def "actualizar traduce la violacion de integridad a ClienteDuplicadoException"() {
        given:
        jpa.findById(5L) >> Optional.of(new ClienteJpaEntity())
        jpa.saveAndFlush(_) >> { throw new DataIntegrityViolationException('duplicado') }

        when:
        adaptador.actualizar(cliente)

        then:
        thrown(ClienteDuplicadoException)
    }

    def "actualizar guarda los cambios y devuelve el dominio"() {
        given:
        jpa.findById(5L) >> Optional.of(new ClienteJpaEntity())

        when:
        def actualizado = adaptador.actualizar(cliente)

        then:
        1 * jpa.saveAndFlush(_) >> { ClienteJpaEntity e -> e }
        actualizado.nombre == 'Ana'
    }

    def "eliminar llama deleteById"() {
        when:
        adaptador.eliminar(5L)

        then:
        1 * jpa.deleteById(5L)
    }
}
