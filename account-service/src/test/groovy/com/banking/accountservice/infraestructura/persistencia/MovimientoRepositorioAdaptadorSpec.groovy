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
            new BigDecimal('100'), new BigDecimal('100'), CLAVE)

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
}
