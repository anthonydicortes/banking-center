package com.banking.accountservice.integracion

import com.banking.accountservice.aplicacion.api.CuentaServicio
import com.banking.accountservice.aplicacion.spi.CuentaRepositorio
import com.banking.accountservice.aplicacion.spi.MovimientoRepositorio
import com.banking.accountservice.dominio.entidades.Cuenta
import com.banking.accountservice.dominio.entidades.TipoCuenta
import java.util.concurrent.CompletionException
import org.spockframework.spring.SpringBean
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import spock.lang.Specification

/**
 * Crear una cuenta guarda la cuenta y su movimiento de saldo inicial en una sola transacción: si el movimiento
 * falla, la cuenta (ya insertada) debe quedar revertida. Se fuerza el fallo reemplazando solo el repositorio de
 * movimientos; el de cuentas y la base H2 con sus migraciones son los reales.
 */
@SpringBootTest(properties = [
        'spring.datasource.url=jdbc:h2:mem:rollback-it;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1',
        'spring.kafka.listener.auto-startup=false', 'spring.kafka.admin.auto-create=false'])
class CuentaRollbackIntegracionSpec extends Specification {

    @SpringBean MovimientoRepositorio movimientos = Mock()
    @Autowired CuentaServicio servicio
    @Autowired CuentaRepositorio cuentas

    def "si falla el movimiento de saldo inicial no queda la cuenta guardada (rollback)"() {
        given:
        movimientos.existePorClaveIdempotencia(_) >> false
        movimientos.crear(_) >> { throw new IllegalStateException('falla simulada al insertar el movimiento') }
        def nueva = new Cuenta(null, '777000111', TipoCuenta.AHORROS, new BigDecimal('500'), true, 1L)

        when:
        servicio.crear(nueva).join()

        then:
        def e = thrown(CompletionException)
        e.cause instanceof IllegalStateException
        cuentas.buscarPorNumeroCuenta('777000111').isEmpty()
    }

    def "sin fallo la cuenta y su movimiento se confirman juntos"() {
        given:
        movimientos.existePorClaveIdempotencia(_) >> false
        def nueva = new Cuenta(null, '777000222', TipoCuenta.AHORROS, new BigDecimal('500'), true, 1L)

        when:
        def resultado = servicio.crear(nueva).join()

        then:
        resultado.creada()
        cuentas.buscarPorNumeroCuenta('777000222').present
        1 * movimientos.crear({ it.valor() == new BigDecimal('500.00') && it.saldo() == new BigDecimal('500.00') })
    }
}
