package com.banking.customerservice.infraestructura.mensajeria

import com.banking.customerservice.aplicacion.api.ClienteServicio
import com.banking.customerservice.dominio.entidades.Cliente
import com.fasterxml.jackson.databind.ObjectMapper
import java.time.Duration
import java.time.LocalDate
import org.apache.kafka.clients.consumer.Consumer
import org.apache.kafka.common.serialization.StringDeserializer
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.kafka.core.DefaultKafkaConsumerFactory
import org.springframework.kafka.test.EmbeddedKafkaBroker
import org.springframework.kafka.test.context.EmbeddedKafka
import org.springframework.kafka.test.utils.KafkaTestUtils
import spock.lang.Specification

/** CU-07 / CA-05: contra una base H2 y un broker Kafka embebido reales. */
@SpringBootTest(properties = [
        'spring.datasource.url=jdbc:h2:mem:clientes-it;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1',
        'spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}'])
@EmbeddedKafka(kraft = true, partitions = 1, topics = ['clientes.eventos.v1'])
class ClienteEventosIntegracionSpec extends Specification {

    @Autowired ClienteServicio servicio
    @Autowired EmbeddedKafkaBroker broker
    @Autowired ObjectMapper json

    private Consumer<String, String> consumidor() {
        def propiedades = KafkaTestUtils.consumerProps(broker.brokersAsString, 'prueba-' + UUID.randomUUID(), 'true')
        propiedades['auto.offset.reset'] = 'earliest'
        def c = new DefaultKafkaConsumerFactory<String, String>(propiedades, new StringDeserializer(),
                new StringDeserializer()).createConsumer()
        broker.consumeFromAnEmbeddedTopic(c, 'clientes.eventos.v1')
        c
    }

    def "CA-05: crear, actualizar y eliminar publican CREADO, ACTUALIZADO y ELIMINADO con clave clienteId"() {
        given:
        def datos = new Cliente(null, 'Cliente Evento', 'Femenino', LocalDate.of(1990, 1, 31), 'EV-1', 'Calle 1',
                '3001234567', 'secreta', true)

        when:
        def creado = servicio.crear(datos).get(10, java.util.concurrent.TimeUnit.SECONDS).cliente()
        servicio.actualizar(creado.clienteId, new Cliente(null, 'Cliente Editado', 'Femenino', LocalDate.of(1990, 1, 31),
                'EV-1', 'Calle 1', '3001234567', 'secreta', false)).get(10, java.util.concurrent.TimeUnit.SECONDS)
        servicio.eliminar(creado.clienteId).get(10, java.util.concurrent.TimeUnit.SECONDS)
        def registros = []
        def c = consumidor()
        def limite = System.currentTimeMillis() + 15000
        while (registros.size() < 3 && System.currentTimeMillis() < limite) {
            c.poll(Duration.ofMillis(500)).each { registros << it }
        }
        c.close()
        def mensajes = registros.findAll { it.key() == creado.clienteId.toString() }.collect { json.readValue(it.value(), Map) }

        then:
        mensajes*.tipo == ['CREADO', 'ACTUALIZADO', 'ELIMINADO']
        mensajes*.clienteId.unique() == [creado.clienteId.intValue()]
        mensajes[0].nombre == 'Cliente Evento'
        mensajes[1].nombre == 'Cliente Editado'
        mensajes[1].estado == false
        mensajes.every { !it.containsKey('contrasena') && it.idEvento && it.fecha }
    }
}
