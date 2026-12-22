package com.banking.accountservice.aplicacion.api

import ch.qos.logback.classic.Level
import com.banking.accountservice.CapturaLogs
import com.banking.accountservice.aplicacion.spi.ClienteLocalRepositorio
import com.banking.accountservice.aplicacion.spi.CuentaRepositorio
import com.banking.accountservice.aplicacion.spi.MovimientoRepositorio
import com.banking.accountservice.dominio.entidades.ClienteLocal
import com.banking.accountservice.dominio.entidades.Cuenta
import com.banking.accountservice.dominio.entidades.Movimiento
import com.banking.accountservice.dominio.entidades.TipoCuenta
import com.banking.accountservice.dominio.entidades.TipoMovimiento
import com.banking.accountservice.dominio.eventos.EventoCliente
import com.banking.accountservice.dominio.eventos.TipoEventoCliente
import com.banking.accountservice.dominio.excepciones.CuentaDuplicadaException
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.concurrent.Executor
import org.springframework.transaction.support.TransactionOperations
import spock.lang.Specification

/** Formato de logs de la skill: INFO por cambio de estado con ids, WARN por repeticiones, sin datos sensibles. */
class ServiciosLogsSpec extends Specification {

    Executor sincrono = { Runnable t -> t.run() } as Executor
    def tx = TransactionOperations.withoutTransaction()
    Clock reloj = Clock.fixed(Instant.parse('2022-02-10T14:30:00Z'), ZoneOffset.UTC)
    LocalDateTime ahora = LocalDateTime.of(2022, 2, 10, 14, 30)

    CuentaRepositorio cuentas = Mock()
    MovimientoRepositorio movimientos = Mock()
    ClienteLocalRepositorio clientes = Mock()
    def cuentaServicio = new CuentaServicioImpl(cuentas, movimientos, tx, sincrono)
    def movimientoServicio = new MovimientoServicioImpl(movimientos, cuentas, tx, sincrono, reloj)
    def clienteLocalServicio = new ClienteLocalServicioImpl(clientes, tx, sincrono)

    List<CapturaLogs> capturas = []
    def logsDe(Class c) { def l = new CapturaLogs(c); capturas << l; l }
    def cleanup() { capturas*.close() }

    Cuenta guardada = new Cuenta(1L, '478758', TipoCuenta.AHORROS, new BigDecimal('2000'), true, 3L)
    Cuenta nueva = new Cuenta(null, '478758', TipoCuenta.AHORROS, new BigDecimal('2000'), true, 3L)
    UUID clave = UUID.fromString('0192f3a4-0000-7000-8000-000000000001')
    Movimiento ultimo = new Movimiento(10L, 1L, ahora, TipoMovimiento.RETIRO, new BigDecimal('-100'),
            new BigDecimal('1900'), UUID.randomUUID(), null)

    def "cuentas: crear, actualizar y eliminar registran INFO con ids y sin el número de cuenta"() {
        given:
        def logs = logsDe(CuentaServicioImpl)
        cuentas.crear(nueva) >> guardada
        movimientos.existePorClaveIdempotencia(_) >> false
        cuentas.buscarPorId(1L) >> Optional.of(guardada)
        cuentas.actualizar(_) >> guardada

        when:
        cuentaServicio.crear(nueva).join()
        cuentaServicio.actualizar(1L, nueva).join()
        cuentaServicio.eliminar(1L).join()

        then:
        logs.mensajes(Level.INFO) == ['Cuenta creada: cuentaId=1, clienteId=3', 'Cuenta actualizada: cuentaId=1',
                                      'Cuenta eliminada: cuentaId=1']
        logs.eventos.every { !it.formattedMessage.contains('478758') }
    }

    def "cuentas: crear repetida registra WARN con el cuentaId existente"() {
        given:
        def logs = logsDe(CuentaServicioImpl)
        cuentas.crear(nueva) >> { throw new CuentaDuplicadaException() }
        cuentas.buscarPorNumeroCuenta('478758') >> Optional.of(guardada)

        when:
        cuentaServicio.crear(nueva).join()

        then:
        logs.mensajes(Level.WARN) == ['Solicitud de creación repetida: la cuenta ya fue creada con este número de cuenta, no se crea otra: cuentaId=1']
        logs.mensajes(Level.INFO).isEmpty()
    }

    def "cuentas: saldo inicial repetido registra WARN con el cuentaId"() {
        given:
        def logs = logsDe(CuentaServicioImpl)
        cuentas.crear(nueva) >> guardada
        movimientos.existePorClaveIdempotencia(_) >> true

        when:
        cuentaServicio.crear(nueva).join()

        then:
        logs.mensajes(Level.WARN) == ['Solicitud de saldo inicial repetida: el movimiento ya existe con esta clave de idempotencia, no se crea otro: cuentaId=1']
    }

    def "movimientos: registrar y corregir registran INFO con ids; una repetición solo WARN"() {
        given:
        def logs = logsDe(MovimientoServicioImpl)
        cuentas.buscarPorNumeroCuentaParaActualizar('478758') >> Optional.of(guardada)
        cuentas.buscarPorIdParaActualizar(1L) >> Optional.of(guardada)
        movimientos.buscarPorClaveIdempotencia(_) >> Optional.empty()
        movimientos.buscarUltimoDeCuenta(1L) >> Optional.of(ultimo)
        movimientos.buscarPorId(10L) >> Optional.of(ultimo)
        movimientos.existeReversaDe(10L) >> false
        movimientos.crear(_) >> { Movimiento m -> new Movimiento(11L, m.cuentaId(), m.fecha(), m.tipo(), m.valor(),
                m.saldo(), m.claveIdempotencia(), m.reversaDe()) }

        when:
        movimientoServicio.registrar('478758', new BigDecimal('-100'), clave).join()
        movimientoServicio.corregir(10L, new BigDecimal('-50'), UUID.randomUUID()).join()

        then:
        logs.mensajes(Level.INFO) == ['Movimiento registrado: movimientoId=11, cuentaId=1, tipo=Retiro',
                                      'Movimiento corregido por reverso: movimientoId=10, nuevoMovimientoId=11, cuentaId=1']
        logs.mensajes(Level.WARN).isEmpty()
    }

    def "movimientos: una clave repetida registra WARN y ningún INFO de cambio de estado"() {
        given:
        def logs = logsDe(MovimientoServicioImpl)
        cuentas.buscarPorNumeroCuentaParaActualizar('478758') >> Optional.of(guardada)
        movimientos.buscarPorClaveIdempotencia(clave) >> Optional.of(
                new Movimiento(11L, 1L, ahora, TipoMovimiento.RETIRO, new BigDecimal('-100'), new BigDecimal('1900'), clave, null))

        when:
        movimientoServicio.registrar('478758', new BigDecimal('-100'), clave).join()

        then:
        logs.mensajes(Level.WARN) == ['Solicitud de movimiento repetida: ya existe un movimiento con esta clave de idempotencia, no se crea otro: claveIdempotencia=0192f3a4-0000-7000-8000-000000000001']
        logs.mensajes(Level.INFO).isEmpty()
    }

    def "cliente local: aplicar un evento registra INFO con idEvento, tipo y clienteId, sin el nombre"() {
        given:
        def logs = logsDe(ClienteLocalServicioImpl)
        clientes.buscarPorId(7L) >> Optional.empty()
        def id = UUID.fromString('11111111-1111-1111-1111-111111111111')

        when:
        clienteLocalServicio.aplicar(new EventoCliente(id, TipoEventoCliente.CREADO, ahora, 7L, 'Jose Lema', true)).join()
        clienteLocalServicio.aplicar(new EventoCliente(id, TipoEventoCliente.ELIMINADO, ahora, 7L, 'Jose Lema', true)).join()

        then:
        logs.mensajes(Level.INFO) == [
                'Evento de cliente aplicado: idEvento=11111111-1111-1111-1111-111111111111, tipo=CREADO, clienteId=7',
                'Evento de cliente aplicado, copia local eliminada: idEvento=11111111-1111-1111-1111-111111111111, clienteId=7']
        logs.eventos.every { !it.formattedMessage.contains('Jose') }
    }

    def "cliente local: un evento más viejo registra INFO de ignorado y no cambia la copia"() {
        given:
        def logs = logsDe(ClienteLocalServicioImpl)
        clientes.buscarPorId(7L) >> Optional.of(new ClienteLocal(7L, 'n', true, ahora.plusMinutes(5)))

        when:
        clienteLocalServicio.aplicar(new EventoCliente(UUID.randomUUID(), TipoEventoCliente.ACTUALIZADO, ahora, 7L, 'n', true)).join()

        then:
        logs.mensajes(Level.INFO).size() == 1
        logs.mensajes(Level.INFO)[0].startsWith('Evento ignorado por ser más viejo que la copia local')
        0 * clientes.guardar(_)
    }
}
