package com.banking.customerservice.infraestructura.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class ConfiguracionKafka {

    /** Tópico de eventos de cliente; se crea al arrancar si el broker está disponible. */
    @Bean
    public NewTopic topicoClientes(@Value("${mensajeria.topico-clientes}") String nombre) {
        return TopicBuilder.name(nombre).partitions(1).replicas(1).build();
    }
}
