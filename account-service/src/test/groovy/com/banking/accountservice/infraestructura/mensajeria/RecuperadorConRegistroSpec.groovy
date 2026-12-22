package com.banking.accountservice.infraestructura.mensajeria

import ch.qos.logback.classic.Level
import com.banking.accountservice.CapturaLogs
import org.apache.kafka.clients.consumer.ConsumerRecord
import org.springframework.kafka.listener.ConsumerRecordRecoverer
import spock.lang.Specification

class RecuperadorConRegistroSpec extends Specification {

    ConsumerRecordRecoverer delegado = Mock()
    def recuperador = new RecuperadorConRegistro(delegado)
    CapturaLogs logs = new CapturaLogs(RecuperadorConRegistro)

    def cleanup() { logs.close() }

    def "al agotar los reintentos registra WARN con tópico, partición, offset y clave, sin el cuerpo, y delega al DLT"() {
        given:
        def registro = new ConsumerRecord<String, String>('clientes.eventos.v1', 0, 42L, '9002', 'no es json')
        def error = new IllegalStateException('JSON inválido')

        when:
        recuperador.accept(registro, error)

        then:
        1 * delegado.accept(registro, error)
        logs.mensajes(Level.WARN) == ['Evento descartado tras agotar los reintentos, se envía al tópico de errores: topico=clientes.eventos.v1, particion=0, offset=42, clave=9002']
        logs.eventos*.formattedMessage.every { !it.contains('no es json') }
        logs.mensajes(Level.ERROR).isEmpty()
    }
}
