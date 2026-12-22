package com.banking.accountservice.infraestructura.persistencia

import com.banking.accountservice.dominio.entidades.Movimiento
import com.banking.accountservice.dominio.entidades.TipoMovimiento
import com.banking.accountservice.dominio.excepciones.MovimientoDuplicadoException
import java.time.LocalDateTime
import org.mapstruct.factory.Mappers
import org.springframework.dao.DataIntegrityViolationException
import spock.lang.Specification

class MovimientoRepositorioAdaptadorSpec extends Specification {

    MovimientoJpaRepositorio jpa = Mock()
    MovimientoRepositorioAdaptador adaptador = new MovimientoRepositorioAdaptador(jpa, Mappers.getMapper(MovimientoMapeador))
    static final CLAVE = UUID.fromString('53f79c18-009f-5dab-8e98-ba44a73d568b')

    Movimiento nuevo = new Movimiento(null, 1L, LocalDateTime.of(2022, 2, 10, 9, 30), TipoMovimiento.DEPOSITO,
            new BigDecimal('100'), new BigDecimal('100'), CLAVE, null)

    def "crear guarda el movimiento y devuelve el guardado"() {
        when:
        def creado = adaptador.crear(nuevo)

        then:
        1 * jpa.saveAndFlush({ MovimientoJpaEntity e -> e.claveIdempotencia == CLAVE }) >> { MovimientoJpaEntity e -> e.id = 3L; e }
        creado.id() == 3L
    }

    def "crear traduce la violación de la clave única a MovimientoDuplicadoException"() {
        given:
        jpa.saveAndFlush(_) >> { throw new DataIntegrityViolationException('duplicado') }

        when:
        adaptador.crear(nuevo)

        then:
        thrown(MovimientoDuplicadoException)
    }

    def "existePorClaveIdempotencia consulta el repositorio JPA"() {
        given:
        jpa.existsByClaveIdempotencia(CLAVE) >> true

        expect:
        adaptador.existePorClaveIdempotencia(CLAVE)
        !adaptador.existePorClaveIdempotencia(UUID.randomUUID())
    }

    def "buscarPorClaveIdempotencia, buscarUltimoDeCuenta y buscarPorId traducen la entidad a dominio"() {
        given:
        def entidad = new MovimientoJpaEntity(id: 4L, cuentaId: 1L, fecha: LocalDateTime.of(2022, 2, 10, 9, 30),
                tipo: 'Retiro', valor: new BigDecimal('-10.00'), saldo: new BigDecimal('90.00'),
                claveIdempotencia: CLAVE, reversaDe: 2L)
        jpa.findByClaveIdempotencia(CLAVE) >> Optional.of(entidad)
        jpa.findFirstByCuentaIdOrderByIdDesc(1L) >> Optional.of(entidad)
        jpa.findById(4L) >> Optional.of(entidad)

        expect:
        adaptador.buscarPorClaveIdempotencia(CLAVE).get().reversaDe() == 2L
        adaptador.buscarUltimoDeCuenta(1L).get().saldo() == new BigDecimal('90.00')
        adaptador.buscarPorId(4L).get().tipo() == TipoMovimiento.RETIRO
    }

    def "listar usa el orden del repositorio (más reciente primero)"() {
        given:
        def entidad = new MovimientoJpaEntity(id: 4L, cuentaId: 1L, fecha: LocalDateTime.of(2022, 2, 10, 9, 30),
                tipo: 'Deposito', valor: BigDecimal.TEN, saldo: BigDecimal.TEN, claveIdempotencia: CLAVE)
        jpa.findAllByOrderByFechaDescIdDesc() >> [entidad]

        expect:
        adaptador.listar()*.id() == [4L]
    }

    def "existeReversaDe consulta el repositorio JPA"() {
        given:
        jpa.existsByReversaDe(2L) >> true

        expect:
        adaptador.existeReversaDe(2L)
        !adaptador.existeReversaDe(3L)
    }

    def "listarDeCuentaEntre consulta por cuenta y rango y convierte a dominio"() {
        given:
        def desde = LocalDateTime.of(2022, 2, 1, 0, 0)
        def hasta = LocalDateTime.of(2022, 3, 1, 0, 0)
        def entidad = new MovimientoJpaEntity()
        entidad.id = 4L
        entidad.cuentaId = 1L
        entidad.fecha = LocalDateTime.of(2022, 2, 10, 9, 30)
        entidad.tipo = 'Deposito'
        entidad.valor = new BigDecimal('100.00')
        entidad.saldo = new BigDecimal('100.00')
        entidad.claveIdempotencia = CLAVE
        jpa.findByCuentaIdAndFechaGreaterThanEqualAndFechaLessThanOrderByFechaAscIdAsc(1L, desde, hasta) >> [entidad]

        expect:
        adaptador.listarDeCuentaEntre(1L, desde, hasta)*.id() == [4L]
    }
}
