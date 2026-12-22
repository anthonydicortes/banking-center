package com.banking.customerservice.infraestructura.mensajeria

import com.banking.customerservice.dominio.eventos.EventoCliente
import com.banking.customerservice.dominio.eventos.TipoEventoCliente
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.SerializationFeature
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import java.time.LocalDateTime
import java.util.concurrent.CompletableFuture
import org.mapstruct.factory.Mappers
import org.springframework.kafka.core.KafkaTemplate
import spock.lang.Specification

class ClienteEventoPublicadorKafkaSpec extends Specification {

    KafkaTemplate<String, String> plantilla = Mock()
    ObjectMapper json = new ObjectMapper().registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
    def publicador = new ClienteEventoPublicadorKafka(plantilla, json, Mappers.getMapper(EventoClienteMapeador),
            'clientes.eventos.v1')

    def "CU-07: publica en el tópico con clave clienteId y el JSON del contrato"() {
        given:
        def evento = new EventoCliente(UUID.fromString('11111111-1111-1111-1111-111111111111'),
                TipoEventoCliente.ACTUALIZADO, LocalDateTime.of(2026, 12, 22, 10, 15, 30), 5L, 'Jose Lema', true)

        when:
        publicador.publicar(evento)

        then:
        1 * plantilla.send('clientes.eventos.v1', '5', { String cuerpo ->
            def m = json.readValue(cuerpo, Map)
            m == [idEvento: '11111111-1111-1111-1111-111111111111', tipo: 'ACTUALIZADO',
                  fecha: '2026-12-22T10:15:30', clienteId: 5, nombre: 'Jose Lema', estado: true]
        }) >> CompletableFuture.completedFuture(null)
    }

    def "CU-07: un fallo del broker se registra y no lanza excepción"() {
        given:
        def evento = new EventoCliente(UUID.randomUUID(), TipoEventoCliente.CREADO, LocalDateTime.now(), 1L, 'n', true)
        plantilla.send(_, _, _) >> CompletableFuture.failedFuture(new IllegalStateException('sin broker'))

        when:
        publicador.publicar(evento)

        then:
        noExceptionThrown()
    }
}
