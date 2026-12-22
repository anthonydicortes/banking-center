package com.banking.accountservice.infraestructura.config;

import com.banking.accountservice.infraestructura.mensajeria.RecuperadorConRegistro;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class ConfiguracionKafka {

    /** Se declara también aquí para que el consumidor no falle si arranca antes que customer-service. */
    @Bean
    public NewTopic topicoClientes(@Value("${mensajeria.topico-clientes}") String nombre) {
        return TopicBuilder.name(nombre).partitions(1).replicas(1).build();
    }

    /** Tres reintentos con un segundo de espera; si sigue fallando, el mensaje va a {@code <tópico>-dlt}. */
    @Bean
    public CommonErrorHandler manejadorErroresKafka(KafkaOperations<Object, Object> plantilla) {
        return new DefaultErrorHandler(new RecuperadorConRegistro(new DeadLetterPublishingRecoverer(plantilla)),
                new FixedBackOff(1000L, 3));
    }
}
