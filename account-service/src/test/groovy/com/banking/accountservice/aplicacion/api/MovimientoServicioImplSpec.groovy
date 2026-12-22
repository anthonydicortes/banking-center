package com.banking.accountservice.aplicacion.api

import com.banking.accountservice.aplicacion.spi.CuentaRepositorio
import com.banking.accountservice.aplicacion.spi.MovimientoRepositorio
import com.banking.accountservice.dominio.entidades.Cuenta
import com.banking.accountservice.dominio.entidades.Movimiento
import com.banking.accountservice.dominio.entidades.TipoCuenta
import com.banking.accountservice.dominio.entidades.TipoMovimiento
import com.banking.accountservice.dominio.excepciones.CuentaNoEncontradaException
import com.banking.accountservice.dominio.excepciones.MovimientoDuplicadoException
import com.banking.accountservice.dominio.excepciones.MovimientoNoCorregibleException
import com.banking.accountservice.dominio.excepciones.MovimientoNoEncontradoException
import com.banking.accountservice.dominio.excepciones.SaldoNoDisponibleException
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.concurrent.CompletionException
import java.util.concurrent.Executor
import org.springframework.transaction.support.TransactionOperations
import spock.lang.Specification

class MovimientoServicioImplSpec extends Specification {

    MovimientoRepositorio movimientos = Mock()
    CuentaRepositorio cuentas = Mock()
    Executor ejecutorSincrono = { Runnable tarea -> tarea.run() } as Executor
    Clock reloj = Clock.fixed(Instant.parse('2022-02-10T14:30:00Z'), ZoneOffset.UTC)
    LocalDateTime ahora = LocalDateTime.of(2022, 2, 10, 14, 30)
    MovimientoServicioImpl servicio = new MovimientoServicioImpl(
            movimientos, cuentas, TransactionOperations.withoutTransaction(), ejecutorSincrono, reloj)

    UUID clave = UUID.fromString('0192f3a4-0000-7000-8000-000000000001')
    Cuenta cuenta = new Cuenta(1L, '478758', TipoCuenta.AHORROS, new BigDecimal('2000'), true, 1L)
    Movimiento ultimo = new Movimiento(10L, 1L, ahora, TipoMovimiento.DEPOSITO, new BigDecimal('2000'),
            new BigDecimal('2000'), UUID.randomUUID(), null)

    def "CU-M3: registra un retiro sobre el saldo del último movimiento y bloquea la cuenta"() {
        given:
        cuentas.buscarPorNumeroCuentaParaActualizar('478758') >> Optional.of(cuenta)
        movimientos.buscarPorClaveIdempotencia(clave) >> Optional.empty()
        movimientos.buscarUltimoDeCuenta(1L) >> Optional.of(ultimo)
        Movimiento guardado = null

        when:
        def resultado = servicio.registrar('478758', new BigDecimal('-575'), clave).join()

        then:
        1 * movimientos.crear(_ as Movimiento) >> { Movimiento m -> guardado = m; m }
        resultado.creado()
        resultado.movimiento().numeroCuenta() == '478758'
        guardado.tipo() == TipoMovimiento.RETIRO
        guardado.valor() == new BigDecimal('-575.00')
        guardado.saldo() == new BigDecimal('1425.00')
        guardado.fecha() == ahora
        guardado.claveIdempotencia() == clave
    }

    def "CU-M3: sin movimientos previos parte del saldo inicial de la cuenta"() {
        given:
        def sinSaldo = new Cuenta(3L, '495878', TipoCuenta.AHORROS, BigDecimal.ZERO, true, 3L)
        cuentas.buscarPorNumeroCuentaParaActualizar('495878') >> Optional.of(sinSaldo)
        movimientos.buscarPorClaveIdempotencia(clave) >> Optional.empty()
        movimientos.buscarUltimoDeCuenta(3L) >> Optional.empty()

        when:
        def resultado = servicio.registrar('495878', new BigDecimal('150'), clave).join()

        then:
        1 * movimientos.crear(_ as Movimiento) >> { Movimiento m -> m }
        resultado.movimiento().movimiento().saldo() == new BigDecimal('150.00')
    }

    def "CU-M3: una cuenta inexistente falla con CuentaNoEncontradaException"() {
        given:
        cuentas.buscarPorNumeroCuentaParaActualizar('1') >> Optional.empty()

        when:
        servicio.registrar('1', BigDecimal.TEN, clave).join()

        then:
        0 * movimientos.crear(*_)
        def e = thrown(CompletionException)
        e.cause instanceof CuentaNoEncontradaException
        e.cause.message == 'La cuenta con número 1 no existe'
    }

    def "F3: un retiro sin saldo falla con 'Saldo no disponible' y no guarda nada"() {
        given:
        cuentas.buscarPorNumeroCuentaParaActualizar('478758') >> Optional.of(cuenta)
        movimientos.buscarPorClaveIdempotencia(clave) >> Optional.empty()
        movimientos.buscarUltimoDeCuenta(1L) >> Optional.of(ultimo)

        when:
        servicio.registrar('478758', new BigDecimal('-2000.01'), clave).join()

        then:
        0 * movimientos.crear(*_)
        def e = thrown(CompletionException)
        e.cause instanceof SaldoNoDisponibleException
        e.cause.message == 'Saldo no disponible'
    }

    def "RN-M4: con una clave repetida devuelve el movimiento guardado y no crea otro"() {
        given:
        cuentas.buscarPorNumeroCuentaParaActualizar('478758') >> Optional.of(cuenta)
        movimientos.buscarPorClaveIdempotencia(clave) >> Optional.of(ultimo)

        when:
        def resultado = servicio.registrar('478758', new BigDecimal('-575'), clave).join()

        then:
        0 * movimientos.crear(*_)
        !resultado.creado()
        resultado.movimiento().movimiento().is(ultimo)
    }

    def "RN-M4: una clave usada en otra cuenta falla con MovimientoDuplicadoException"() {
        given:
        def otra = new Cuenta(2L, '225487', TipoCuenta.CORRIENTE, new BigDecimal('100'), true, 2L)
        cuentas.buscarPorNumeroCuentaParaActualizar('225487') >> Optional.of(otra)
        movimientos.buscarPorClaveIdempotencia(clave) >> Optional.of(ultimo)

        when:
        servicio.registrar('225487', BigDecimal.TEN, clave).join()

        then:
        def e = thrown(CompletionException)
        e.cause instanceof MovimientoDuplicadoException
    }

    def "CU-M1: lista los movimientos con el número de su cuenta"() {
        given:
        cuentas.listar() >> [cuenta]
        movimientos.listar() >> [ultimo]

        when:
        def lista = servicio.listar().join()

        then:
        lista.size() == 1
        lista[0].numeroCuenta() == '478758'
        lista[0].movimiento().is(ultimo)
    }

    def "CU-M2: consulta un movimiento por id"() {
        given:
        movimientos.buscarPorId(10L) >> Optional.of(ultimo)
        cuentas.buscarPorId(1L) >> Optional.of(cuenta)

        expect:
        servicio.consultarPorId(10L).join().numeroCuenta() == '478758'
    }

    def "CU-M2: un movimiento inexistente falla con MovimientoNoEncontradoException"() {
        given:
        movimientos.buscarPorId(99L) >> Optional.empty()

        when:
        servicio.consultarPorId(99L).join()

        then:
        def e = thrown(CompletionException)
        e.cause instanceof MovimientoNoEncontradoException
        e.cause.message == 'El movimiento con id 99 no existe'
    }

    def "CU-M4: corregir registra el reverso y el movimiento nuevo con las claves esperadas"() {
        given:
        def original = new Movimiento(11L, 1L, ahora, TipoMovimiento.RETIRO, new BigDecimal('-575'),
                new BigDecimal('1425'), UUID.randomUUID(), null)
        movimientos.buscarPorId(11L) >> Optional.of(original)
        cuentas.buscarPorIdParaActualizar(1L) >> Optional.of(cuenta)
        movimientos.buscarPorClaveIdempotencia(clave) >> Optional.empty()
        movimientos.existeReversaDe(11L) >> false
        movimientos.buscarUltimoDeCuenta(1L) >> Optional.of(original)
        def guardados = []

        when:
        def corregido = servicio.corregir(11L, new BigDecimal('-500'), clave).join()

        then:
        2 * movimientos.crear(_ as Movimiento) >> { Movimiento m -> guardados << m; m }
        guardados[0].reversaDe() == 11L
        guardados[0].valor() == new BigDecimal('575.00')
        guardados[0].saldo() == new BigDecimal('2000.00')
        guardados[0].claveIdempotencia() == Movimiento.claveDerivada(clave, 'reverso')
        guardados[1].valor() == new BigDecimal('-500.00')
        guardados[1].saldo() == new BigDecimal('1500.00')
        guardados[1].claveIdempotencia() == clave
        corregido.movimiento().is(guardados[1])
    }

    def "CU-M4: un movimiento ya corregido falla con MovimientoNoCorregibleException"() {
        given:
        movimientos.buscarPorId(11L) >> Optional.of(ultimo)
        cuentas.buscarPorIdParaActualizar(1L) >> Optional.of(cuenta)
        movimientos.buscarPorClaveIdempotencia(clave) >> Optional.empty()
        movimientos.existeReversaDe(11L) >> true

        when:
        servicio.corregir(11L, BigDecimal.TEN, clave).join()

        then:
        0 * movimientos.crear(*_)
        def e = thrown(CompletionException)
        e.cause instanceof MovimientoNoCorregibleException
        e.cause.message == 'El movimiento ya fue corregido'
    }

    def "CU-M4: si la corrección deja el saldo negativo no se guarda ni el reverso"() {
        given:
        movimientos.buscarPorId(10L) >> Optional.of(ultimo)
        cuentas.buscarPorIdParaActualizar(1L) >> Optional.of(cuenta)
        movimientos.buscarPorClaveIdempotencia(clave) >> Optional.empty()
        movimientos.existeReversaDe(10L) >> false
        movimientos.buscarUltimoDeCuenta(1L) >> Optional.of(ultimo)

        when:
        servicio.corregir(10L, new BigDecimal('-5000'), clave).join()

        then:
        0 * movimientos.crear(*_)
        def e = thrown(CompletionException)
        e.cause instanceof SaldoNoDisponibleException
    }

    def "RN-M4: corregir con una clave repetida devuelve el movimiento guardado"() {
        given:
        movimientos.buscarPorId(10L) >> Optional.of(ultimo)
        cuentas.buscarPorIdParaActualizar(1L) >> Optional.of(cuenta)
        movimientos.buscarPorClaveIdempotencia(clave) >> Optional.of(ultimo)

        when:
        def resultado = servicio.corregir(10L, BigDecimal.TEN, clave).join()

        then:
        0 * movimientos.crear(*_)
        resultado.movimiento().is(ultimo)
    }

    def "CU-M4: corregir un movimiento inexistente falla con MovimientoNoEncontradoException"() {
        given:
        movimientos.buscarPorId(99L) >> Optional.empty()

        when:
        servicio.corregir(99L, BigDecimal.TEN, clave).join()

        then:
        def e = thrown(CompletionException)
        e.cause instanceof MovimientoNoEncontradoException
    }
}
