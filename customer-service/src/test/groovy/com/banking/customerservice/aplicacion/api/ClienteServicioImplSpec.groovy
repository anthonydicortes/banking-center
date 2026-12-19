package com.banking.customerservice.aplicacion.api

import com.banking.customerservice.aplicacion.spi.ClienteRepositorio
import com.banking.customerservice.dominio.entidades.Cliente
import com.banking.customerservice.dominio.excepciones.ClienteNoEncontradoException
import java.util.concurrent.CompletionException
import java.util.concurrent.Executor
import org.springframework.transaction.support.TransactionOperations
import java.time.LocalDate
import spock.lang.Specification

class ClienteServicioImplSpec extends Specification {

    ClienteRepositorio repositorio = Mock()
    Executor ejecutorSincrono = { Runnable tarea -> tarea.run() } as Executor
    ClienteServicioImpl servicio = new ClienteServicioImpl(
            repositorio, TransactionOperations.withoutTransaction(), ejecutorSincrono)

    Cliente jose = new Cliente(1L, 'Jose Lema', 'Masculino', LocalDate.of(1990, 5, 15), '1700000001', 'Otavalo sn y principal',
            '098254785', 'jose.lema', '1234', true)

    def "CU-02: lista todos los clientes del repositorio"() {
        given:
        repositorio.listar() >> [jose]

        when:
        def clientes = servicio.listar().join()

        then:
        clientes*.clienteId == ['jose.lema']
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
}
