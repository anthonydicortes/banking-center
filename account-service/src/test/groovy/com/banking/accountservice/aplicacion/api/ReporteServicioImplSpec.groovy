package com.banking.accountservice.aplicacion.api

import com.banking.accountservice.aplicacion.spi.ClienteLocalRepositorio
import com.banking.accountservice.aplicacion.spi.CuentaRepositorio
import com.banking.accountservice.aplicacion.spi.MovimientoRepositorio
import com.banking.accountservice.dominio.entidades.ClienteLocal
import com.banking.accountservice.dominio.entidades.Cuenta
import com.banking.accountservice.dominio.entidades.Movimiento
import com.banking.accountservice.dominio.entidades.RangoFechas
import com.banking.accountservice.dominio.entidades.TipoCuenta
import com.banking.accountservice.dominio.entidades.TipoMovimiento
import com.banking.accountservice.dominio.excepciones.ClienteNoEncontradoException
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.CompletionException
import java.util.concurrent.Executor
import org.springframework.transaction.support.TransactionOperations
import spock.lang.Specification

class ReporteServicioImplSpec extends Specification {

    ClienteLocalRepositorio clientes = Mock()
    CuentaRepositorio cuentas = Mock()
    MovimientoRepositorio movimientos = Mock()
    Executor sincrono = { Runnable t -> t.run() } as Executor
    def servicio = new ReporteServicioImpl(clientes, cuentas, movimientos, TransactionOperations.withoutTransaction(), sincrono)

    def rango = new RangoFechas(LocalDate.of(2022, 2, 1), LocalDate.of(2022, 2, 28))
    def jose = new ClienteLocal(1L, 'Jose Lema', true, LocalDateTime.of(2000, 1, 1, 0, 0))
    def ahorros = new Cuenta(10L, '478758', TipoCuenta.AHORROS, new BigDecimal('2000'), true, 1L)
    def corriente = new Cuenta(11L, '495878', TipoCuenta.CORRIENTE, new BigDecimal('0'), true, 1L)

    private static Movimiento mov(long id, long cuenta, String tipo, String valor, String saldo) {
        new Movimiento(id, cuenta, LocalDateTime.of(2022, 2, 10, 9, 0), TipoMovimiento.desdeEtiqueta(tipo),
                new BigDecimal(valor), new BigDecimal(saldo), UUID.randomUUID(), null)
    }

    def "F4: devuelve las cuentas del cliente con saldo disponible y movimientos del rango"() {
        given:
        def retiro = mov(2, 10, 'Retiro', '-575', '1425')
        def deposito = mov(1, 10, 'Deposito', '2000', '2000')
        clientes.buscarPorId(1L) >> Optional.of(jose)
        cuentas.listarPorClienteId(1L) >> [ahorros, corriente]
        movimientos.buscarUltimoDeCuenta(10L) >> Optional.of(retiro)
        movimientos.buscarUltimoDeCuenta(11L) >> Optional.empty()
        movimientos.listarDeCuentaEntre(10L, rango.desde(), rango.hasta()) >> [deposito, retiro]
        movimientos.listarDeCuentaEntre(11L, rango.desde(), rango.hasta()) >> []

        when:
        def reporte = servicio.estadoDeCuenta(1L, rango).join()

        then:
        reporte.cliente() == jose
        reporte.rango() == rango
        reporte.cuentas()*.saldoDisponible() == [new BigDecimal('1425'), new BigDecimal('0')]
        reporte.cuentas()[0].movimientos() == [deposito, retiro]
        reporte.cuentas()[0].totalDepositos() == new BigDecimal('2000.00')
        reporte.cuentas()[0].totalRetiros() == new BigDecimal('-575.00')
        reporte.cuentas()[1].movimientos().isEmpty()
        reporte.cuentas()[1].totalDepositos() == BigDecimal.ZERO.setScale(2)
    }

    def "F4: el saldo disponible es el del último movimiento aunque no haya movimientos en el rango"() {
        given:
        clientes.buscarPorId(1L) >> Optional.of(jose)
        cuentas.listarPorClienteId(1L) >> [ahorros]
        movimientos.buscarUltimoDeCuenta(10L) >> Optional.of(mov(9, 10, 'Retiro', '-100', '1900'))
        movimientos.listarDeCuentaEntre(*_) >> []

        expect:
        servicio.estadoDeCuenta(1L, rango).join().cuentas()[0].saldoDisponible() == new BigDecimal('1900')
    }

    def "F4: un cliente sin cuentas devuelve la lista vacía"() {
        given:
        clientes.buscarPorId(1L) >> Optional.of(jose)
        cuentas.listarPorClienteId(1L) >> []

        expect:
        servicio.estadoDeCuenta(1L, rango).join().cuentas().isEmpty()
    }

    def "F4: un cliente que no está en la copia local falla con ClienteNoEncontradoException"() {
        given:
        clientes.buscarPorId(99L) >> Optional.empty()

        when:
        servicio.estadoDeCuenta(99L, rango).join()

        then:
        0 * cuentas.listarPorClienteId(_)
        def e = thrown(CompletionException)
        e.cause instanceof ClienteNoEncontradoException
        e.cause.message == 'El cliente con id 99 no existe'
    }
}
