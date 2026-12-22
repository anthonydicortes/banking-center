package com.banking.customerservice.infraestructura.mensajeria

import ch.qos.logback.classic.Level
import com.banking.customerservice.CapturaLogs
import com.banking.customerservice.dominio.eventos.EventoCliente
import com.banking.customerservice.dominio.eventos.TipoEventoCliente
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import java.time.LocalDateTime
import java.util.concurrent.CompletableFuture
import org.mapstruct.factory.Mappers
import org.springframework.kafka.core.KafkaTemplate
import spock.lang.Specification

class ClienteEventoPublicadorKafkaLogsSpec extends Specification {

    KafkaTemplate<String, String> plantilla = Mock()
    def publicador = new ClienteEventoPublicadorKafka(plantilla, new ObjectMapper().registerModule(new JavaTimeModule()),
            Mappers.getMapper(EventoClienteMapeador), 'clientes.eventos.v1')
    CapturaLogs logs = new CapturaLogs(ClienteEventoPublicadorKafka)
    def evento = new EventoCliente(UUID.fromString('11111111-1111-1111-1111-111111111111'), TipoEventoCliente.CREADO,
            LocalDateTime.now(), 5L, 'Jose Lema', true)

    def cleanup() { logs.close() }

    def "un evento publicado registra INFO con idEvento, tipo y clienteId, sin el nombre"() {
        given:
        plantilla.send(_, _, _) >> CompletableFuture.completedFuture(null)

        when:
        publicador.publicar(evento)

        then:
        logs.mensajes(Level.INFO) == ['Evento de cliente publicado: idEvento=11111111-1111-1111-1111-111111111111, tipo=CREADO, clienteId=5']
    }

    def "un fallo del broker registra WARN con la excepción y nunca ERROR"() {
        given:
        plantilla.send(_, _, _) >> CompletableFuture.failedFuture(new IllegalStateException('sin broker'))

        when:
        publicador.publicar(evento)

        then:
        logs.mensajes(Level.WARN) == ['No se pudo publicar el evento en Kafka, la operación ya estaba confirmada: idEvento=11111111-1111-1111-1111-111111111111, tipo=CREADO, clienteId=5']
        logs.mensajes(Level.ERROR).isEmpty()
    }
}
