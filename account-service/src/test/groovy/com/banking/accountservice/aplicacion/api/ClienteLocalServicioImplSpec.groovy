package com.banking.accountservice.aplicacion.api

import com.banking.accountservice.aplicacion.spi.ClienteLocalRepositorio
import com.banking.accountservice.dominio.entidades.ClienteLocal
import com.banking.accountservice.dominio.eventos.EventoCliente
import com.banking.accountservice.dominio.eventos.TipoEventoCliente
import java.time.LocalDateTime
import java.util.concurrent.CompletionException
import java.util.concurrent.Executor
import org.springframework.transaction.support.TransactionOperations
import spock.lang.Specification

class ClienteLocalServicioImplSpec extends Specification {

    static final LocalDateTime T10 = LocalDateTime.of(2026, 12, 22, 10, 0)

    ClienteLocalRepositorio repositorio = Mock()
    Executor sincrono = { Runnable t -> t.run() } as Executor
    ClienteLocalServicioImpl servicio = new ClienteLocalServicioImpl(repositorio,
            TransactionOperations.withoutTransaction(), sincrono)

    private EventoCliente evento(TipoEventoCliente tipo, LocalDateTime fecha, String nombre = 'Jose Lema') {
        new EventoCliente(UUID.randomUUID(), tipo, fecha, 7L, nombre, true)
    }

    def "un cliente creado se guarda como copia local con la fecha del evento"() {
        given:
        repositorio.buscarPorId(7L) >> Optional.empty()

        when:
        servicio.aplicar(evento(TipoEventoCliente.CREADO, T10)).join()

        then:
        1 * repositorio.guardar(new ClienteLocal(7L, 'Jose Lema', true, T10))
    }

    def "un evento más nuevo reemplaza la copia existente"() {
        given:
        repositorio.buscarPorId(7L) >> Optional.of(new ClienteLocal(7L, 'Viejo', true, T10))

        when:
        servicio.aplicar(evento(TipoEventoCliente.ACTUALIZADO, T10.plusMinutes(1), 'Nuevo')).join()

        then:
        1 * repositorio.guardar(new ClienteLocal(7L, 'Nuevo', true, T10.plusMinutes(1)))
    }

    def "repetir el mismo evento deja la copia igual (idempotente)"() {
        given:
        def mismo = evento(TipoEventoCliente.ACTUALIZADO, T10)
        repositorio.buscarPorId(7L) >> Optional.of(new ClienteLocal(7L, 'Jose Lema', true, T10))

        when:
        servicio.aplicar(mismo).join()
        servicio.aplicar(mismo).join()

        then:
        2 * repositorio.guardar(new ClienteLocal(7L, 'Jose Lema', true, T10))
    }

    def "un evento más viejo que la copia se ignora"() {
        given:
        repositorio.buscarPorId(7L) >> Optional.of(new ClienteLocal(7L, 'Nuevo', true, T10))

        when:
        servicio.aplicar(evento(TipoEventoCliente.ACTUALIZADO, T10.minusMinutes(1), 'Viejo')).join()
        servicio.aplicar(evento(TipoEventoCliente.ELIMINADO, T10.minusMinutes(1))).join()

        then:
        0 * repositorio.guardar(_)
        0 * repositorio.eliminar(_)
    }

    def "un cliente eliminado borra la copia, exista o no"() {
        given:
        repositorio.buscarPorId(7L) >> existente

        when:
        servicio.aplicar(evento(TipoEventoCliente.ELIMINADO, T10)).join()

        then:
        1 * repositorio.eliminar(7L)
        0 * repositorio.guardar(_)

        where:
        existente << [Optional.empty(), Optional.of(new ClienteLocal(7L, 'n', true, T10.minusDays(1)))]
    }

    def "si el repositorio falla el error llega al llamador como CompletionException"() {
        given:
        repositorio.buscarPorId(_) >> { throw new IllegalStateException('base caída') }

        when:
        servicio.aplicar(evento(TipoEventoCliente.CREADO, T10)).join()

        then:
        def e = thrown(CompletionException)
        e.cause instanceof IllegalStateException
    }
}
