package com.banking.accountservice.aplicacion.api

import com.banking.accountservice.aplicacion.spi.CuentaRepositorio
import com.banking.accountservice.aplicacion.spi.MovimientoRepositorio
import com.banking.accountservice.dominio.entidades.Cuenta
import com.banking.accountservice.dominio.entidades.Movimiento
import com.banking.accountservice.dominio.entidades.TipoCuenta
import com.banking.accountservice.dominio.entidades.TipoMovimiento
import com.banking.accountservice.dominio.excepciones.CuentaDuplicadaException
import com.banking.accountservice.dominio.excepciones.CuentaNoEncontradaException
import com.banking.accountservice.dominio.excepciones.MovimientoDuplicadoException
import java.util.concurrent.CompletionException
import java.util.concurrent.Executor
import org.springframework.transaction.support.TransactionOperations
import spock.lang.Specification

class CuentaServicioImplSpec extends Specification {

    CuentaRepositorio repositorio = Mock()
    MovimientoRepositorio movimientos = Mock()
    Executor ejecutorSincrono = { Runnable tarea -> tarea.run() } as Executor
    CuentaServicioImpl servicio = new CuentaServicioImpl(
            repositorio, movimientos, TransactionOperations.withoutTransaction(), ejecutorSincrono)

    Cuenta existente = new Cuenta(1L, '478758', TipoCuenta.AHORROS, new BigDecimal('2000'), true, 1L)
    Cuenta nueva = new Cuenta(null, '585545', TipoCuenta.CORRIENTE, new BigDecimal('1000'), true, 1L)

    def "CU-01: lista todas las cuentas del repositorio"() {
        given:
        repositorio.listar() >> [existente]

        when:
        def cuentas = servicio.listar().join()

        then:
        cuentas*.id() == [1L]
    }

    def "CU-01: sin cuentas devuelve una lista vacía"() {
        given:
        repositorio.listar() >> []

        expect:
        servicio.listar().join().isEmpty()
    }

    def "CU-02: consulta una cuenta existente por su id"() {
        given:
        repositorio.buscarPorId(1L) >> Optional.of(existente)

        expect:
        servicio.consultarPorId(1L).join().is(existente)
    }

    def "CU-02: una cuenta inexistente falla con CuentaNoEncontradaException"() {
        given:
        repositorio.buscarPorId(99L) >> Optional.empty()

        when:
        servicio.consultarPorId(99L).join()

        then:
        def e = thrown(CompletionException)
        e.cause instanceof CuentaNoEncontradaException
        e.cause.message == 'La cuenta con id 99 no existe'
    }

    def "CU-03: crea una cuenta nueva insertando directamente, sin buscar antes"() {
        when:
        def resultado = servicio.crear(nueva).join()

        then:
        1 * repositorio.crear(nueva) >> existente
        0 * repositorio.buscarPorNumeroCuenta(_)
        resultado.creada()
        resultado.cuenta().is(existente)
    }

    def "CU-03: al crear una cuenta registra un depósito por el saldo inicial"() {
        given:
        Movimiento registrado = null

        when:
        servicio.crear(nueva).join()

        then:
        1 * repositorio.crear(nueva) >> new Cuenta(5L, '585545', TipoCuenta.CORRIENTE, new BigDecimal('1000'), true, 1L)
        1 * movimientos.existePorClaveIdempotencia(Movimiento.claveSaldoInicial('585545')) >> false
        1 * movimientos.crear(_ as Movimiento) >> { Movimiento m -> registrado = m; m }
        registrado.cuentaId() == 5L
        registrado.tipo() == TipoMovimiento.DEPOSITO
        registrado.valor() == new BigDecimal('1000.00')
        registrado.saldo() == new BigDecimal('1000.00')
        registrado.claveIdempotencia() == Movimiento.claveSaldoInicial('585545')
    }

    def "CU-03: con saldo inicial cero no registra ningún movimiento"() {
        given:
        def sinSaldo = new Cuenta(null, '495878', TipoCuenta.AHORROS, BigDecimal.ZERO, true, 3L)

        when:
        servicio.crear(sinSaldo).join()

        then:
        1 * repositorio.crear(sinSaldo) >> new Cuenta(7L, '495878', TipoCuenta.AHORROS, BigDecimal.ZERO, true, 3L)
        0 * movimientos._
    }

    def "CU-03: si el movimiento de saldo inicial ya existe no se crea otro"() {
        when:
        def resultado = servicio.crear(nueva).join()

        then:
        1 * repositorio.crear(nueva) >> existente
        1 * movimientos.existePorClaveIdempotencia(_) >> true
        0 * movimientos.crear(_)
        resultado.creada()
    }

    def "CU-03: si falla el movimiento propaga el error para que se revierta también la cuenta"() {
        when:
        servicio.crear(nueva).join()

        then:
        1 * repositorio.crear(nueva) >> existente
        1 * movimientos.crear(_) >> { throw new MovimientoDuplicadoException() }
        def e = thrown(CompletionException)
        e.cause instanceof MovimientoDuplicadoException
    }

    def "CU-03: si el número de cuenta ya existe devuelve la cuenta guardada"() {
        when:
        def resultado = servicio.crear(nueva).join()

        then:
        1 * repositorio.crear(nueva) >> { throw new CuentaDuplicadaException() }
        1 * repositorio.buscarPorNumeroCuenta('585545') >> Optional.of(existente)
        0 * movimientos._
        !resultado.creada()
        resultado.cuenta().is(existente)
    }

    def "CU-03: si el insert falla y no hay cuenta con ese número propaga CuentaDuplicadaException"() {
        when:
        servicio.crear(nueva).join()

        then:
        1 * repositorio.crear(nueva) >> { throw new CuentaDuplicadaException() }
        1 * repositorio.buscarPorNumeroCuenta('585545') >> Optional.empty()
        def e = thrown(CompletionException)
        e.cause instanceof CuentaDuplicadaException
        e.cause.message == 'Ya existe una cuenta con el mismo número de cuenta'
    }

    def "CU-04: actualiza la cuenta con el id de la ruta y los datos nuevos"() {
        given:
        repositorio.buscarPorId(1L) >> Optional.of(existente)
        Cuenta recibida = null

        when:
        def actualizada = servicio.actualizar(1L, nueva).join()

        then:
        1 * repositorio.actualizar(_ as Cuenta) >> { Cuenta c -> recibida = c; c }
        recibida.id() == 1L
        recibida.numeroCuenta() == '585545'
        recibida.tipo() == TipoCuenta.CORRIENTE
        recibida.saldoInicial() == new BigDecimal('1000.00')
        recibida.estado()
        recibida.clienteId() == 1L
        actualizada.is(recibida)
    }

    def "CU-04: actualizar una cuenta inexistente falla con CuentaNoEncontradaException"() {
        given:
        repositorio.buscarPorId(99L) >> Optional.empty()

        when:
        servicio.actualizar(99L, nueva).join()

        then:
        0 * repositorio.actualizar(*_)
        def e = thrown(CompletionException)
        e.cause instanceof CuentaNoEncontradaException
        e.cause.message == 'La cuenta con id 99 no existe'
    }

    def "CU-04: actualizar con el número de cuenta de otra cuenta falla con CuentaDuplicadaException"() {
        given:
        repositorio.buscarPorId(1L) >> Optional.of(existente)
        repositorio.actualizar(_) >> { throw new CuentaDuplicadaException() }

        when:
        servicio.actualizar(1L, nueva).join()

        then:
        def e = thrown(CompletionException)
        e.cause instanceof CuentaDuplicadaException
        e.cause.message == 'Ya existe una cuenta con el mismo número de cuenta'
    }

    def "CU-05: elimina una cuenta existente"() {
        given:
        repositorio.buscarPorId(1L) >> Optional.of(existente)

        when:
        servicio.eliminar(1L).join()

        then:
        1 * repositorio.eliminar(1L)
    }

    def "CU-05: eliminar una cuenta inexistente falla con CuentaNoEncontradaException"() {
        given:
        repositorio.buscarPorId(99L) >> Optional.empty()

        when:
        servicio.eliminar(99L).join()

        then:
        0 * repositorio.eliminar(*_)
        def e = thrown(CompletionException)
        e.cause instanceof CuentaNoEncontradaException
        e.cause.message == 'La cuenta con id 99 no existe'
    }
}
