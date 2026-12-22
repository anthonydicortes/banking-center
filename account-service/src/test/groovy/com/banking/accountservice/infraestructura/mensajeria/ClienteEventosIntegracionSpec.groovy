package com.banking.accountservice.infraestructura.mensajeria

import com.banking.accountservice.aplicacion.spi.ClienteLocalRepositorio
import com.banking.accountservice.dominio.entidades.ClienteLocal
import java.time.Duration
import java.time.LocalDateTime
import org.apache.kafka.common.serialization.StringDeserializer
import org.awaitility.Awaitility
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.kafka.core.DefaultKafkaConsumerFactory
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.kafka.test.EmbeddedKafkaBroker
import org.springframework.kafka.test.context.EmbeddedKafka
import org.springframework.kafka.test.utils.KafkaTestUtils
import spock.lang.Specification

/** Consumo real de clientes.eventos.v1 sobre H2 (con sus migraciones) y un broker Kafka embebido. */
@SpringBootTest(properties = [
        'spring.datasource.url=jdbc:h2:mem:cuentas-it;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1',
        'spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}'])
@EmbeddedKafka(kraft = true, partitions = 1, topics = ['clientes.eventos.v1', 'clientes.eventos.v1-dlt'])
class ClienteEventosIntegracionSpec extends Specification {

    @Autowired KafkaTemplate<String, String> plantilla
    @Autowired ClienteLocalRepositorio repositorio
    @Autowired EmbeddedKafkaBroker broker

    private static String mensaje(String id, String tipo, LocalDateTime fecha, long clienteId, String nombre) {
        """{"idEvento":"${id}","tipo":"${tipo}","fecha":"${fecha}","clienteId":${clienteId},"nombre":"${nombre}","estado":true}"""
    }

    private void esperar(Closure condicion) {
        Awaitility.await().atMost(Duration.ofSeconds(20)).pollInterval(Duration.ofMillis(200)).until({ condicion() })
    }

    def "la migración siembra los clientes 1, 2 y 3 como copia local"() {
        expect:
        repositorio.buscarPorId(1L).get().nombre == 'Jose Lema'
        repositorio.buscarPorId(3L).get().nombre == 'Juan Osorio'
    }

    def "CREADO, ACTUALIZADO y ELIMINADO mantienen la copia; repetir o llegar tarde no la altera"() {
        given:
        def t = LocalDateTime.now().plusYears(1).withNano(0)
        def creado = mensaje(UUID.randomUUID().toString(), 'CREADO', t, 9001, 'Ana Uno')
        def actualizado = mensaje(UUID.randomUUID().toString(), 'ACTUALIZADO', t.plusSeconds(10), 9001, 'Ana Dos')
        def viejo = mensaje(UUID.randomUUID().toString(), 'ACTUALIZADO', t.plusSeconds(5), 9001, 'Ana Vieja')

        when: 'se crea y se entrega duplicado'
        plantilla.send('clientes.eventos.v1', '9001', creado)
        plantilla.send('clientes.eventos.v1', '9001', creado)
        esperar { repositorio.buscarPorId(9001L).present }

        then:
        repositorio.buscarPorId(9001L).get().nombre == 'Ana Uno'

        when: 'se actualiza y luego llega un evento anterior'
        plantilla.send('clientes.eventos.v1', '9001', actualizado)
        plantilla.send('clientes.eventos.v1', '9001', viejo)
        esperar { repositorio.buscarPorId(9001L).get().nombre == 'Ana Dos' }

        then:
        repositorio.buscarPorId(9001L).get().nombre == 'Ana Dos'

        when:
        plantilla.send('clientes.eventos.v1', '9001', mensaje(UUID.randomUUID().toString(), 'ELIMINADO', t.plusSeconds(20), 9001, 'Ana Dos'))
        esperar { repositorio.buscarPorId(9001L).empty }

        then:
        repositorio.buscarPorId(9001L).empty
    }

    def "un mensaje inválido termina en el tópico DLT y no frena los siguientes"() {
        given:
        def propiedades = KafkaTestUtils.consumerProps(broker.brokersAsString, 'dlt-' + UUID.randomUUID(), 'true')
        propiedades['auto.offset.reset'] = 'earliest'
        def dlt = new DefaultKafkaConsumerFactory<String, String>(propiedades, new StringDeserializer(),
                new StringDeserializer()).createConsumer()
        broker.consumeFromAnEmbeddedTopic(dlt, 'clientes.eventos.v1-dlt')

        when:
        plantilla.send('clientes.eventos.v1', '9002', 'no es json')
        plantilla.send('clientes.eventos.v1', '9003',
                mensaje(UUID.randomUUID().toString(), 'CREADO', LocalDateTime.now().plusYears(1).withNano(0), 9003, 'Bea'))
        esperar { repositorio.buscarPorId(9003L).present }
        def recibido = KafkaTestUtils.getSingleRecord(dlt, 'clientes.eventos.v1-dlt', Duration.ofSeconds(20))
        dlt.close()

        then:
        recibido.value() == 'no es json'
        repositorio.buscarPorId(9003L).present
    }
}
