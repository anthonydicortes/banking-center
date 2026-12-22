package com.banking.accountservice.infraestructura.mensajeria

import com.banking.accountservice.aplicacion.api.ClienteLocalServicio
import com.banking.accountservice.dominio.eventos.EventoCliente
import com.banking.accountservice.dominio.eventos.TipoEventoCliente
import com.fasterxml.jackson.core.JsonProcessingException
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.SerializationFeature
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import java.time.LocalDateTime
import java.util.concurrent.CompletableFuture
import org.mapstruct.factory.Mappers
import spock.lang.Specification

class ClienteEventoConsumidorSpec extends Specification {

    ClienteLocalServicio servicio = Mock()
    ObjectMapper json = new ObjectMapper().registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
    def consumidor = new ClienteEventoConsumidor(servicio, json, Mappers.getMapper(EventoClienteMapeador))

    def "convierte el JSON del contrato en un evento de dominio y lo aplica"() {
        when:
        consumidor.consumir('''{"idEvento":"11111111-1111-1111-1111-111111111111","tipo":"ELIMINADO",
            "fecha":"2026-12-22T10:15:30","clienteId":5,"nombre":"Jose Lema","estado":true}''')

        then:
        1 * servicio.aplicar(new EventoCliente(UUID.fromString('11111111-1111-1111-1111-111111111111'),
                TipoEventoCliente.ELIMINADO, LocalDateTime.of(2026, 12, 22, 10, 15, 30), 5L, 'Jose Lema', true)) >>
                CompletableFuture.completedFuture(null)
    }

    def "un JSON inválido lanza la excepción para que el mensaje se reintente y vaya al DLT"() {
        when:
        consumidor.consumir('no es json')

        then:
        thrown(JsonProcessingException)
        0 * servicio.aplicar(_)
    }
}
