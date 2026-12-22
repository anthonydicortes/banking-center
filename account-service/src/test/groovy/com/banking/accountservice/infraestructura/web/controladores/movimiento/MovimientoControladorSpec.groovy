package com.banking.accountservice.infraestructura.web.controladores.movimiento

import com.banking.accountservice.aplicacion.api.MovimientoDetalle
import com.banking.accountservice.aplicacion.api.MovimientoServicio
import com.banking.accountservice.aplicacion.api.ResultadoMovimiento
import com.banking.accountservice.dominio.entidades.Movimiento
import com.banking.accountservice.dominio.entidades.TipoMovimiento
import com.banking.accountservice.dominio.excepciones.CuentaNoEncontradaException
import com.banking.accountservice.dominio.excepciones.MovimientoNoCorregibleException
import com.banking.accountservice.dominio.excepciones.MovimientoNoEncontradoException
import com.banking.accountservice.dominio.excepciones.SaldoNoDisponibleException
import com.banking.accountservice.infraestructura.excepciones.ManejadorExcepciones
import com.banking.accountservice.infraestructura.web.controladores.movimiento.dtos.MovimientoDtoMapeador
import java.time.LocalDateTime
import java.util.concurrent.CompletableFuture
import org.mapstruct.factory.Mappers
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.MvcResult
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean
import spock.lang.Specification

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*

class MovimientoControladorSpec extends Specification {

    MovimientoServicio servicio = Mock()
    MockMvc mvc = MockMvcBuilders.standaloneSetup(new MovimientoControlador(servicio, Mappers.getMapper(MovimientoDtoMapeador)))
            .setControllerAdvice(new ManejadorExcepciones())
            .setValidator(validador())
            .build()

    static final CLAVE = '0192f3a4-0000-7000-8000-000000000001'
    static final CUERPO = '{"numeroCuenta":"478758","valor":-575}'

    MovimientoDetalle detalle = new MovimientoDetalle(
            new Movimiento(10L, 1L, LocalDateTime.of(2022, 2, 10, 14, 30), TipoMovimiento.RETIRO,
                    new BigDecimal('-575'), new BigDecimal('1425'), UUID.fromString(CLAVE), null), '478758')

    static LocalValidatorFactoryBean validador() {
        def v = new LocalValidatorFactoryBean()
        v.afterPropertiesSet()
        v
    }

    private def asincrono(def peticion) {
        MvcResult r = mvc.perform(peticion).andExpect(request().asyncStarted()).andReturn()
        mvc.perform(asyncDispatch(r))
    }

    private def registrar(String cuerpo = CUERPO, String clave = CLAVE) {
        def peticion = post('/movimientos').contentType(MediaType.APPLICATION_JSON).content(cuerpo)
        clave ? peticion.header('Idempotency-Key', clave) : peticion
    }

    private def corregir(String cuerpo = '{"valor":-500}') {
        put('/movimientos/10').header('Idempotency-Key', CLAVE).contentType(MediaType.APPLICATION_JSON).content(cuerpo)
    }

    def "CU-M1: GET /movimientos responde 200 con la lista"() {
        given:
        servicio.listar() >> CompletableFuture.completedFuture([detalle])

        expect:
        asincrono(get('/movimientos'))
                .andExpect(status().isOk())
                .andExpect(jsonPath('$[0].id').value(10))
                .andExpect(jsonPath('$[0].cuentaId').value(1))
                .andExpect(jsonPath('$[0].numeroCuenta').value('478758'))
                .andExpect(jsonPath('$[0].tipo').value('Retiro'))
                .andExpect(jsonPath('$[0].valor').value(-575))
                .andExpect(jsonPath('$[0].saldo').value(1425))
    }

    def "CU-M2: GET /movimientos/{id} inexistente responde 404 con el cuerpo en español"() {
        given:
        servicio.consultarPorId(99L) >> CompletableFuture.failedFuture(new MovimientoNoEncontradoException(99L))

        expect:
        asincrono(get('/movimientos/99'))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath('$.error').value('No encontrado'))
                .andExpect(jsonPath('$.mensaje').value('El movimiento con id 99 no existe'))
                .andExpect(jsonPath('$.ruta').value('/movimientos/99'))
    }

    def "un id no numérico responde 400 y no 500"() {
        expect:
        mvc.perform(get('/movimientos/abc')).andExpect(status().isBadRequest())
    }

    def "CU-M3: POST nuevo responde 201 con Location"() {
        given:
        servicio.registrar('478758', new BigDecimal('-575'), UUID.fromString(CLAVE)) >>
                CompletableFuture.completedFuture(new ResultadoMovimiento(detalle, true))

        expect:
        asincrono(registrar())
                .andExpect(status().isCreated())
                .andExpect(header().string('Location', '/movimientos/10'))
                .andExpect(jsonPath('$.saldo').value(1425))
    }

    def "RN-M4: POST con una clave repetida responde 200 con el movimiento guardado"() {
        given:
        servicio.registrar(_, _, _) >> CompletableFuture.completedFuture(new ResultadoMovimiento(detalle, false))

        expect:
        asincrono(registrar()).andExpect(status().isOk()).andExpect(jsonPath('$.id').value(10))
    }

    def "F3: POST sin saldo responde 422 con el mensaje exacto 'Saldo no disponible'"() {
        given:
        servicio.registrar(_, _, _) >> CompletableFuture.failedFuture(new SaldoNoDisponibleException())

        expect:
        asincrono(registrar())
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath('$.error').value('Regla de negocio'))
                .andExpect(jsonPath('$.mensaje').value('Saldo no disponible'))
    }

    def "CU-M3: POST con una cuenta inexistente responde 404"() {
        given:
        servicio.registrar(_, _, _) >> CompletableFuture.failedFuture(new CuentaNoEncontradaException('478758'))

        expect:
        asincrono(registrar())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath('$.mensaje').value('La cuenta con número 478758 no existe'))
    }

    def "POST sin el encabezado Idempotency-Key responde 400"() {
        expect:
        mvc.perform(registrar(CUERPO, null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath('$.mensaje').value("Falta el encabezado 'Idempotency-Key'"))
    }

    def "POST con una clave que no es UUID responde 400"() {
        expect:
        mvc.perform(registrar(CUERPO, 'no-es-uuid'))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath('$.mensaje').value("El parámetro 'Idempotency-Key' tiene un valor inválido"))
    }

    def "POST con #caso responde 400 por validación"() {
        expect:
        mvc.perform(registrar(cuerpo)).andExpect(status().isBadRequest())

        where:
        caso                 | cuerpo
        'valor cero'         | '{"numeroCuenta":"478758","valor":0}'
        'valor ausente'      | '{"numeroCuenta":"478758"}'
        'cuenta ausente'     | '{"valor":10}'
        'cuenta no numérica' | '{"numeroCuenta":"abc","valor":10}'
        'JSON ilegible'      | '{"numeroCuenta":'
    }

    def "CU-M4: PUT responde 200 con el movimiento corregido"() {
        given:
        servicio.corregir(10L, new BigDecimal('-500'), UUID.fromString(CLAVE)) >> CompletableFuture.completedFuture(detalle)

        expect:
        asincrono(corregir()).andExpect(status().isOk()).andExpect(jsonPath('$.id').value(10))
    }

    def "CU-M4: PUT de un movimiento ya corregido responde 409"() {
        given:
        servicio.corregir(_, _, _) >> CompletableFuture.failedFuture(
                new MovimientoNoCorregibleException('El movimiento ya fue corregido'))

        expect:
        asincrono(corregir())
                .andExpect(status().isConflict())
                .andExpect(jsonPath('$.mensaje').value('El movimiento ya fue corregido'))
    }

    def "CU-M4: PUT con valor cero responde 400"() {
        expect:
        mvc.perform(corregir('{"valor":0}')).andExpect(status().isBadRequest())
    }
}
