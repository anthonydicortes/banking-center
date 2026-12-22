package com.banking.customerservice.aplicacion.api

import ch.qos.logback.classic.Level
import com.banking.customerservice.CapturaLogs
import com.banking.customerservice.aplicacion.spi.ClienteEventoPublicador
import com.banking.customerservice.aplicacion.spi.ClienteRepositorio
import com.banking.customerservice.dominio.entidades.Cliente
import com.banking.customerservice.dominio.excepciones.ClienteDuplicadoException
import java.time.Clock
import java.time.LocalDate
import java.util.concurrent.Executor
import org.springframework.transaction.support.TransactionOperations
import spock.lang.Specification

/** Formato de logs de la skill: INFO por cambio de estado con ids, WARN por degradación, sin datos personales. */
class ClienteServicioLogsSpec extends Specification {

    ClienteRepositorio repositorio = Mock()
    ClienteEventoPublicador publicador = Mock()
    Executor sincrono = { Runnable t -> t.run() } as Executor
    ClienteServicioImpl servicio = new ClienteServicioImpl(repositorio, TransactionOperations.withoutTransaction(),
            sincrono, publicador, Clock.systemDefaultZone())
    CapturaLogs logs = new CapturaLogs(ClienteServicioImpl)

    Cliente jose = new Cliente(7L, 'Jose Lema', 'Masculino', LocalDate.of(1990, 5, 15), '1700000001', 'Otavalo',
            '098254785', 'secreta', true)
    Cliente nuevo = new Cliente(null, 'Jose Lema', 'Masculino', LocalDate.of(1990, 5, 15), '1700000001', 'Otavalo',
            '098254785', 'secreta', true)

    def cleanup() { logs.close() }

    def "crear registra INFO 'Cliente creado' con el id y sin datos personales"() {
        given:
        repositorio.crear(nuevo) >> jose

        when:
        servicio.crear(nuevo).join()

        then:
        logs.mensajes(Level.INFO) == ['Cliente creado: clienteId=7']
    }

    def "crear repetido registra WARN con el clienteId existente y no la identificación"() {
        given:
        repositorio.crear(nuevo) >> { throw new ClienteDuplicadoException() }
        repositorio.buscarPorIdentificacion('1700000001') >> Optional.of(jose)

        when:
        servicio.crear(nuevo).join()

        then:
        logs.mensajes(Level.WARN) == ['Solicitud de creación repetida: el cliente ya fue creado con esta identificación, no se crea otro: clienteId=7']
        logs.mensajes(Level.INFO).isEmpty()
        logs.eventos.every { !it.formattedMessage.contains('1700000001') && !it.formattedMessage.contains('Jose') }
    }

    def "actualizar y eliminar registran INFO con el id"() {
        given:
        repositorio.buscarPorId(7L) >> Optional.of(jose)
        repositorio.actualizar(_) >> { Cliente c -> c }

        when:
        servicio.actualizar(7L, nuevo).join()
        servicio.eliminar(7L).join()

        then:
        logs.mensajes(Level.INFO) == ['Cliente actualizado: clienteId=7', 'Cliente eliminado: clienteId=7']
    }

    def "un fallo al publicar el evento registra WARN con la excepción y nunca ERROR"() {
        given:
        repositorio.crear(nuevo) >> jose
        publicador.publicar(_) >> { throw new IllegalStateException('broker caído') }

        when:
        servicio.crear(nuevo).join()

        then:
        logs.mensajes(Level.WARN) == ['No se pudo publicar el evento, la operación ya estaba confirmada: tipo=CREADO, clienteId=7']
        logs.eventos.find { it.level == Level.WARN }.throwableProxy.className == 'java.lang.IllegalStateException'
        logs.mensajes(Level.ERROR).isEmpty()
    }

    def "si la operación falla no se registra ningún INFO de cambio de estado"() {
        given:
        repositorio.buscarPorId(99L) >> Optional.empty()

        when:
        servicio.eliminar(99L).join()

        then:
        thrown(java.util.concurrent.CompletionException)
        logs.eventos.isEmpty()
    }
}
