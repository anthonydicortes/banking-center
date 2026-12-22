package com.banking.accountservice.infraestructura.mensajeria;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.listener.ConsumerRecordRecoverer;

/** Deja una línea WARN cuando un mensaje agota sus reintentos y se envía al tópico de errores (DLT). */
public class RecuperadorConRegistro implements ConsumerRecordRecoverer {

    private static final Logger LOG = LoggerFactory.getLogger(RecuperadorConRegistro.class);

    private final ConsumerRecordRecoverer delegado;

    public RecuperadorConRegistro(ConsumerRecordRecoverer delegado) {
        this.delegado = delegado;
    }

    @Override
    public void accept(ConsumerRecord<?, ?> registro, Exception error) {
        LOG.warn("Evento descartado tras agotar los reintentos, se envía al tópico de errores: topico={}, "
                        + "particion={}, offset={}, clave={}", registro.topic(), registro.partition(), registro.offset(),
                registro.key(), error);
        delegado.accept(registro, error);
    }
}
