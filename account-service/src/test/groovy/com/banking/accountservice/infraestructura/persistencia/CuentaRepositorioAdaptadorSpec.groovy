package com.banking.accountservice.infraestructura.persistencia

import com.banking.accountservice.dominio.entidades.Cuenta
import com.banking.accountservice.dominio.entidades.TipoCuenta
import com.banking.accountservice.dominio.excepciones.CuentaDuplicadaException
import com.banking.accountservice.dominio.excepciones.CuentaNoEncontradaException
import org.mapstruct.factory.Mappers
import org.springframework.dao.DataIntegrityViolationException
import spock.lang.Specification

class CuentaRepositorioAdaptadorSpec extends Specification {

    CuentaJpaRepositorio jpa = Mock()
    CuentaMapeador mapeador = Mappers.getMapper(CuentaMapeador)
    CuentaRepositorioAdaptador adaptador = new CuentaRepositorioAdaptador(jpa, mapeador)

    Cuenta cuenta = new Cuenta(5L, '478758', TipoCuenta.AHORROS, new BigDecimal('10'), true, 1L)

    CuentaJpaEntity guardada() {
        def e = new CuentaJpaEntity()
        e.id = 5L
        e.numeroCuenta = '478758'
        e.tipo = 'Ahorros'
        e.saldoInicial = new BigDecimal('10.00')
        e.estado = true
        e.clienteId = 1L
        e
    }

    def "crear guarda la cuenta"() {
        when:
        def creada = adaptador.crear(cuenta)

        then:
        1 * jpa.saveAndFlush({ CuentaJpaEntity e -> e.numeroCuenta == '478758' }) >> guardada()
        creada.numeroCuenta() == '478758'
    }

    def "crear traduce la violacion de integridad a CuentaDuplicadaException"() {
        given:
        jpa.saveAndFlush(_) >> { throw new DataIntegrityViolationException('duplicado') }

        when:
        adaptador.crear(cuenta)

        then:
        thrown(CuentaDuplicadaException)
    }

    def "buscarPorNumeroCuenta devuelve la cuenta guardada"() {
        given:
        jpa.findByNumeroCuenta('478758') >> Optional.of(guardada())

        expect:
        adaptador.buscarPorNumeroCuenta('478758').get().id() == 5L
    }

    def "buscarPorNumeroCuenta devuelve vacío si no existe"() {
        given:
        jpa.findByNumeroCuenta(_) >> Optional.empty()

        expect:
        adaptador.buscarPorNumeroCuenta('0').isEmpty()
    }

    def "actualizar de un id inexistente lanza CuentaNoEncontradaException"() {
        given:
        jpa.findById(5L) >> Optional.empty()

        when:
        adaptador.actualizar(cuenta)

        then:
        thrown(CuentaNoEncontradaException)
    }

    def "actualizar traduce la violacion de integridad a CuentaDuplicadaException"() {
        given:
        jpa.findById(5L) >> Optional.of(new CuentaJpaEntity())
        jpa.saveAndFlush(_) >> { throw new DataIntegrityViolationException('duplicado') }

        when:
        adaptador.actualizar(cuenta)

        then:
        thrown(CuentaDuplicadaException)
    }

    def "actualizar guarda los cambios y devuelve el dominio"() {
        given:
        jpa.findById(5L) >> Optional.of(new CuentaJpaEntity())

        when:
        def actualizada = adaptador.actualizar(cuenta)

        then:
        1 * jpa.saveAndFlush(_) >> { CuentaJpaEntity e -> e }
        actualizada.numeroCuenta() == '478758'
    }

    def "eliminar llama deleteById"() {
        when:
        adaptador.eliminar(5L)

        then:
        1 * jpa.deleteById(5L)
    }

    def "buscarPorNumeroCuentaParaActualizar y buscarPorIdParaActualizar usan las consultas con bloqueo"() {
        given:
        jpa.findConBloqueoByNumeroCuenta('478758') >> Optional.of(guardada())
        jpa.findConBloqueoById(5L) >> Optional.of(guardada())
        jpa.findConBloqueoById(6L) >> Optional.empty()

        expect:
        adaptador.buscarPorNumeroCuentaParaActualizar('478758').get().id() == 5L
        adaptador.buscarPorIdParaActualizar(5L).get().numeroCuenta() == '478758'
        adaptador.buscarPorIdParaActualizar(6L).isEmpty()
    }

    def "listarPorClienteId devuelve las cuentas del cliente en dominio"() {
        given:
        jpa.findByClienteIdOrderByIdAsc(1L) >> [guardada()]

        expect:
        adaptador.listarPorClienteId(1L)*.numeroCuenta() == ['478758']
    }
}
