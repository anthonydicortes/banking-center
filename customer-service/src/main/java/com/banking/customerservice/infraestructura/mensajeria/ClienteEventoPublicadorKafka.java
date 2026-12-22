package com.banking.customerservice.infraestructura.mensajeria;

import com.banking.customerservice.aplicacion.spi.ClienteEventoPublicador;
import com.banking.customerservice.dominio.eventos.EventoCliente;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class ClienteEventoPublicadorKafka implements ClienteEventoPublicador {

    private static final Logger LOG = LoggerFactory.getLogger(ClienteEventoPublicadorKafka.class);

    private final KafkaTemplate<String, String> plantilla;
    private final ObjectMapper json;
    private final EventoClienteMapeador mapeador;
    private final String topico;

    public ClienteEventoPublicadorKafka(KafkaTemplate<String, String> plantilla, ObjectMapper json,
                                        EventoClienteMapeador mapeador,
                                        @Value("${mensajeria.topico-clientes}") String topico) {
        this.plantilla = plantilla;
        this.json = json;
        this.mapeador = mapeador;
        this.topico = topico;
    }

    @Override
    public void publicar(EventoCliente evento) {
        String cuerpo;
        try {
            cuerpo = json.writeValueAsString(mapeador.aMensaje(evento));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("No se pudo serializar el evento " + evento.idEvento(), e);
        }
        // La clave es el clienteId: los eventos de un mismo cliente conservan su orden en la partición.
        plantilla.send(topico, String.valueOf(evento.clienteId()), cuerpo).whenComplete((resultado, error) -> {
            if (error != null) {
                LOG.warn("No se pudo publicar el evento en Kafka, la operación ya estaba confirmada: idEvento={}, "
                        + "tipo={}, clienteId={}", evento.idEvento(), evento.tipo(), evento.clienteId(), error);
            } else {
                LOG.info("Evento de cliente publicado: idEvento={}, tipo={}, clienteId={}", evento.idEvento(), evento.tipo(),
                        evento.clienteId());
            }
        });
    }
}
