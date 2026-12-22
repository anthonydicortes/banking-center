package com.banking.customerservice.aplicacion.api

import com.banking.customerservice.aplicacion.spi.ClienteEventoPublicador
import com.banking.customerservice.aplicacion.spi.ClienteRepositorio
import com.banking.customerservice.dominio.entidades.Cliente
import com.banking.customerservice.dominio.excepciones.ClienteDuplicadoException
import com.banking.customerservice.dominio.excepciones.ClienteNoEncontradoException
import com.banking.customerservice.dominio.eventos.EventoCliente
import com.banking.customerservice.dominio.eventos.TipoEventoCliente
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.concurrent.CompletionException
import java.util.concurrent.Executor
import org.springframework.transaction.support.TransactionOperations
import java.time.LocalDate
import spock.lang.Specification

class ClienteServicioImplSpec extends Specification {

    ClienteRepositorio repositorio = Mock()
    Executor ejecutorSincrono = { Runnable tarea -> tarea.run() } as Executor
    ClienteEventoPublicador publicador = Mock()
    Clock reloj = Clock.fixed(Instant.parse('2026-12-22T10:00:00Z'), ZoneOffset.UTC)
    ClienteServicioImpl servicio = new ClienteServicioImpl(
            repositorio, TransactionOperations.withoutTransaction(), ejecutorSincrono, publicador, reloj)

    Cliente jose = new Cliente(1L, 'Jose Lema', 'Masculino', LocalDate.of(1990, 5, 15), '1700000001', 'Otavalo sn y principal',
            '098254785', '1234', true)

    def "CU-02: lista todos los clientes del repositorio"() {
        given:
        repositorio.listar() >> [jose]

        when:
        def clientes = servicio.listar().join()

        then:
        clientes*.clienteId == [1L]
    }

    def "CU-02: sin clientes devuelve una lista vacía"() {
        given:
        repositorio.listar() >> []

        expect:
        servicio.listar().join().isEmpty()
    }

    def "CU-03: consulta un cliente existente por su id"() {
        given:
        repositorio.buscarPorId(1L) >> Optional.of(jose)

        expect:
        servicio.consultarPorId(1L).join().is(jose)
    }

    def "CU-03 / RN-04: un cliente inexistente falla con ClienteNoEncontradoException"() {
        given:
        repositorio.buscarPorId(99L) >> Optional.empty()

        when:
        servicio.consultarPorId(99L).join()

        then:
        def e = thrown(CompletionException)
        e.cause instanceof ClienteNoEncontradoException
        e.cause.message == 'El cliente con id 99 no existe'
    }

    Cliente nuevo = new Cliente(null, 'Marianela Montalvo', 'Femenino', LocalDate.of(1992, 3, 10), '1700000002', 'Amazonas y NNUU',
            '097548965', '5678', true)

    def "CU-01: crea un cliente nuevo insertando directamente, sin buscar antes"() {
        when:
        def resultado = servicio.crear(nuevo).join()

        then:
        1 * repositorio.crear(nuevo) >> jose
        0 * repositorio.buscarPorIdentificacion(_)
        resultado.creado()
        resultado.cliente().is(jose)
    }

    def "CU-01: si la identificación ya existe devuelve el cliente guardado"() {
        when:
        def resultado = servicio.crear(nuevo).join()

        then:
        1 * repositorio.crear(nuevo) >> { throw new ClienteDuplicadoException() }
        1 * repositorio.buscarPorIdentificacion('1700000002') >> Optional.of(jose)
        !resultado.creado()
        resultado.cliente().is(jose)
    }

    def "CU-01: si el insert falla y no hay cliente con esa identificación propaga ClienteDuplicadoException"() {
        when:
        servicio.crear(nuevo).join()

        then:
        1 * repositorio.crear(nuevo) >> { throw new ClienteDuplicadoException() }
        1 * repositorio.buscarPorIdentificacion('1700000002') >> Optional.empty()
        def e = thrown(CompletionException)
        e.cause instanceof ClienteDuplicadoException
    }

    def "CU-04: actualiza el cliente con el id de la ruta y los datos nuevos"() {
        given:
        repositorio.buscarPorId(1L) >> Optional.of(jose)
        Cliente recibido = null

        when:
        def actualizado = servicio.actualizar(1L, nuevo).join()

        then:
        1 * repositorio.actualizar(_ as Cliente) >> { Cliente c -> recibido = c; c }
        recibido.id == 1L
        recibido.nombre == 'Marianela Montalvo'
        recibido.genero == 'Femenino'
        recibido.fechaNacimiento == LocalDate.of(1992, 3, 10)
        recibido.identificacion == '1700000002'
        recibido.direccion == 'Amazonas y NNUU'
        recibido.telefono == '097548965'
        recibido.clienteId == 1L
        recibido.contrasena == '5678'
        recibido.estado
        actualizado.is(recibido)
    }

    def "CU-04 / RN-04: actualizar un cliente inexistente falla con ClienteNoEncontradoException"() {
        given:
        repositorio.buscarPorId(99L) >> Optional.empty()

        when:
        servicio.actualizar(99L, nuevo).join()

        then:
        0 * repositorio.actualizar(*_)
        def e = thrown(CompletionException)
        e.cause instanceof ClienteNoEncontradoException
    }

    def "CU-04 / RN-01: actualizar con identificación de otro cliente falla con ClienteDuplicadoException"() {
        given:
        repositorio.buscarPorId(1L) >> Optional.of(jose)
        repositorio.actualizar(_) >> { throw new ClienteDuplicadoException() }

        when:
        servicio.actualizar(1L, nuevo).join()

        then:
        def e = thrown(CompletionException)
        e.cause instanceof ClienteDuplicadoException
    }

    def "CU-06: elimina un cliente existente"() {
        given:
        repositorio.buscarPorId(1L) >> Optional.of(jose)

        when:
        servicio.eliminar(1L).join()

        then:
        1 * repositorio.eliminar(1L)
    }

    def "CU-06 / RN-04: eliminar un cliente inexistente falla con ClienteNoEncontradoException"() {
        given:
        repositorio.buscarPorId(99L) >> Optional.empty()

        when:
        servicio.eliminar(99L).join()

        then:
        0 * repositorio.eliminar(*_)
        def e = thrown(CompletionException)
        e.cause instanceof ClienteNoEncontradoException
    }

    def "CU-07: crear publica el evento CREADO con los datos del cliente guardado"() {
        given:
        repositorio.crear(nuevo) >> new Cliente(2L, nuevo.nombre, nuevo.genero, nuevo.fechaNacimiento,
                nuevo.identificacion, nuevo.direccion, nuevo.telefono, nuevo.contrasena, nuevo.estado)

        when:
        servicio.crear(nuevo).join()

        then:
        1 * publicador.publicar({ EventoCliente e ->
            e.tipo() == TipoEventoCliente.CREADO && e.clienteId() == 2L && e.nombre() == 'Marianela Montalvo' &&
                    e.estado() && e.fecha() == LocalDateTime.of(2026, 12, 22, 10, 0) && e.idEvento() != null
        })
    }

    def "CU-07: crear un cliente repetido (200) no publica evento"() {
        given:
        repositorio.crear(nuevo) >> { throw new ClienteDuplicadoException() }
        repositorio.buscarPorIdentificacion('1700000002') >> Optional.of(jose)

        when:
        def resultado = servicio.crear(nuevo).join()

        then:
        !resultado.creado()
        0 * publicador.publicar(_)
    }

    def "CU-07: actualizar publica el evento ACTUALIZADO y eliminar el ELIMINADO"() {
        given:
        repositorio.buscarPorId(1L) >> Optional.of(jose)
        repositorio.actualizar(_) >> { Cliente c -> c }

        when:
        servicio.actualizar(1L, nuevo).join()
        servicio.eliminar(1L).join()

        then:
        1 * publicador.publicar({ it.tipo() == TipoEventoCliente.ACTUALIZADO && it.clienteId() == 1L })
        1 * publicador.publicar({ it.tipo() == TipoEventoCliente.ELIMINADO && it.nombre() == 'Jose Lema' })
    }

    def "CU-07: si la operación falla no se publica ningún evento"() {
        given:
        repositorio.buscarPorId(99L) >> Optional.empty()

        when:
        servicio.eliminar(99L).join()

        then:
        thrown(CompletionException)
        0 * publicador.publicar(_)
    }

    def "CU-07: un fallo al publicar no hace fallar la operación ya confirmada"() {
        given:
        repositorio.buscarPorId(1L) >> Optional.of(jose)
        publicador.publicar(_) >> { throw new IllegalStateException('broker caído') }

        when:
        servicio.eliminar(1L).join()

        then:
        noExceptionThrown()
        1 * repositorio.eliminar(1L)
    }
}
