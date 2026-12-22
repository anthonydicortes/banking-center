package com.banking.accountservice.integracion

import com.banking.accountservice.aplicacion.api.CuentaServicio
import com.banking.accountservice.aplicacion.api.MovimientoServicio
import com.banking.accountservice.aplicacion.api.ReporteServicio
import com.banking.accountservice.dominio.entidades.Cuenta
import com.banking.accountservice.dominio.entidades.RangoFechas
import com.banking.accountservice.dominio.entidades.TipoCuenta
import com.banking.accountservice.dominio.excepciones.SaldoNoDisponibleException
import java.time.LocalDate
import java.util.concurrent.CompletionException
import java.util.concurrent.TimeUnit
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import spock.lang.Specification

/** Casos de uso completos sobre la base H2 real (migraciones Flyway, bloqueo pesimista y transacciones). */
@SpringBootTest(properties = [
        'spring.datasource.url=jdbc:h2:mem:movimientos-it;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1',
        'spring.kafka.listener.auto-startup=false', 'spring.kafka.admin.auto-create=false'])
class MovimientosIntegracionSpec extends Specification {

    @Autowired CuentaServicio cuentas
    @Autowired MovimientoServicio movimientos
    @Autowired ReporteServicio reportes

    private Cuenta crearCuenta(String numero, String saldo) {
        cuentas.crear(new Cuenta(null, numero, TipoCuenta.CORRIENTE, new BigDecimal(saldo), true, 1L)).get(10, TimeUnit.SECONDS).cuenta()
    }

    def "el bloqueo de cuenta evita que dos retiros simultáneos dejen el saldo negativo"() {
        given: 'varias cuentas con 1000 y dos retiros de 700 lanzados a la vez sobre cada una'
        def numeros = (1..10).collect { '88000' + it }
        numeros.each { crearCuenta(it, '1000') }

        when:
        def intentos = numeros.collect { numero ->
            [movimientos.registrar(numero, new BigDecimal('-700'), UUID.randomUUID()),
             movimientos.registrar(numero, new BigDecimal('-700'), UUID.randomUUID())]
        }
        def resultados = intentos.collect { par ->
            par.collect { f ->
                try { f.get(20, TimeUnit.SECONDS); 'aprobado' }
                catch (java.util.concurrent.ExecutionException e) { e.cause.class.simpleName }
            }
        }

        then: 'en cada cuenta exactamente uno se aprueba y el otro es Saldo no disponible'
        resultados.every { it.sort() == ['SaldoNoDisponibleException', 'aprobado'] }

        and: 'el saldo final es 300 en todas'
        numeros.every { numero ->
            def ultimo = movimientos.listar().get(10, TimeUnit.SECONDS).findAll { it.numeroCuenta() == numero }
                    .max { it.movimiento().id() }
            ultimo.movimiento().saldo() == new BigDecimal('300.00')
        }
    }

    def "un retiro sin saldo falla con 'Saldo no disponible' y no deja movimiento"() {
        given:
        crearCuenta('880100', '100')

        when:
        movimientos.registrar('880100', new BigDecimal('-100.01'), UUID.randomUUID()).join()

        then:
        def e = thrown(CompletionException)
        e.cause instanceof SaldoNoDisponibleException
        e.cause.message == 'Saldo no disponible'
        movimientos.listar().join().count { it.numeroCuenta() == '880100' } == 1
    }

    def "repetir la clave de idempotencia devuelve el mismo movimiento sin crear otro"() {
        given:
        crearCuenta('880200', '100')
        def clave = UUID.randomUUID()

        when:
        def primero = movimientos.registrar('880200', new BigDecimal('-10'), clave).join()
        def segundo = movimientos.registrar('880200', new BigDecimal('-10'), clave).join()

        then:
        primero.creado()
        !segundo.creado()
        segundo.movimiento().movimiento().id() == primero.movimiento().movimiento().id()
        movimientos.listar().join().count { it.numeroCuenta() == '880200' } == 2
    }

    def "el reporte lee cliente local, cuentas, saldo disponible y movimientos reales"() {
        given:
        crearCuenta('880300', '1000')
        movimientos.registrar('880300', new BigDecimal('-575'), UUID.randomUUID()).join()

        when:
        def reporte = reportes.estadoDeCuenta(1L, new RangoFechas(LocalDate.now(), LocalDate.now())).join()
        def cuenta = reporte.cuentas().find { it.cuenta().numeroCuenta() == '880300' }

        then:
        reporte.cliente().nombre() == 'Jose Lema'
        cuenta.saldoDisponible() == new BigDecimal('425.00')
        cuenta.movimientos()*.valor() == [new BigDecimal('1000.00'), new BigDecimal('-575.00')]
        cuenta.totalRetiros() == new BigDecimal('-575.00')
    }
}
