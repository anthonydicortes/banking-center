package com.banking.accountservice.infraestructura.mensajeria;

import com.banking.accountservice.aplicacion.api.ClienteLocalServicio;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Recibe los eventos de cliente y los entrega al caso de uso; un error se reintenta y luego va al tópico -dlt. */
@Component
public class ClienteEventoConsumidor {

    private final ClienteLocalServicio servicio;
    private final ObjectMapper json;
    private final EventoClienteMapeador mapeador;

    public ClienteEventoConsumidor(ClienteLocalServicio servicio, ObjectMapper json, EventoClienteMapeador mapeador) {
        this.servicio = servicio;
        this.json = json;
        this.mapeador = mapeador;
    }

    @KafkaListener(topics = "${mensajeria.topico-clientes}", groupId = "${spring.application.name}")
    public void consumir(String cuerpo) throws JsonProcessingException {
        var mensaje = json.readValue(cuerpo, EventoClienteMensaje.class);
        // Se espera el resultado: el offset solo se confirma si el evento quedó aplicado.
        servicio.aplicar(mapeador.aDominio(mensaje)).join();
    }
}
