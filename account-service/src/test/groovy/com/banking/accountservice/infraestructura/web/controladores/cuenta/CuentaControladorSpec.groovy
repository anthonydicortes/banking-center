package com.banking.accountservice.infraestructura.web.controladores.cuenta

import com.banking.accountservice.aplicacion.api.CuentaServicio
import com.banking.accountservice.aplicacion.api.ResultadoCreacion
import com.banking.accountservice.dominio.entidades.Cuenta
import com.banking.accountservice.dominio.entidades.TipoCuenta
import com.banking.accountservice.dominio.excepciones.CuentaDuplicadaException
import com.banking.accountservice.dominio.excepciones.CuentaNoEncontradaException
import com.banking.accountservice.infraestructura.excepciones.ManejadorExcepciones
import com.banking.accountservice.infraestructura.web.controladores.cuenta.dtos.CuentaDtoMapeador
import java.util.concurrent.CompletableFuture
import org.mapstruct.factory.Mappers
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.MvcResult
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean
import spock.lang.Specification

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*

class CuentaControladorSpec extends Specification {

    CuentaServicio servicio = Mock()
    MockMvc mvc = MockMvcBuilders.standaloneSetup(new CuentaControlador(servicio, Mappers.getMapper(CuentaDtoMapeador)))
            .setControllerAdvice(new ManejadorExcepciones())
            .setValidator(validador())
            .build()

    Cuenta cuenta = new Cuenta(1L, '478758', TipoCuenta.AHORROS, 2000G, true, 1L)

    static LocalValidatorFactoryBean validador() {
        def v = new LocalValidatorFactoryBean()
        v.afterPropertiesSet()
        v
    }

    static final String CUERPO = '{"numeroCuenta":"478758","tipo":"Ahorros","saldoInicial":2000,"estado":true,"clienteId":1}'

    private def asincrono(def peticion) {
        MvcResult r = mvc.perform(peticion).andExpect(request().asyncStarted()).andReturn()
        mvc.perform(asyncDispatch(r))
    }

    private def enviar(String cuerpo = CUERPO) {
        post('/cuentas').contentType(MediaType.APPLICATION_JSON).content(cuerpo)
    }

    def "GET /cuentas responde 200 con la lista"() {
        given:
        servicio.listar() >> CompletableFuture.completedFuture([cuenta])

        expect:
        asincrono(get('/cuentas'))
                .andExpect(status().isOk())
                .andExpect(jsonPath('$[0].id').value(1))
                .andExpect(jsonPath('$[0].numeroCuenta').value('478758'))
                .andExpect(jsonPath('$[0].tipo').value('Ahorros'))
                .andExpect(jsonPath('$[0].estado').value(true))
                .andExpect(jsonPath('$[0].clienteId').value(1))
    }

    def "GET /cuentas/{id} responde 200 con la cuenta"() {
        given:
        servicio.consultarPorId(1L) >> CompletableFuture.completedFuture(cuenta)

        expect:
        asincrono(get('/cuentas/1'))
                .andExpect(status().isOk())
                .andExpect(jsonPath('$.saldoInicial').value(2000))
    }

    def "GET /cuentas/{id} inexistente responde 404 con el cuerpo de error en español"() {
        given:
        servicio.consultarPorId(99L) >> CompletableFuture.failedFuture(new CuentaNoEncontradaException(99L))

        expect:
        asincrono(get('/cuentas/99'))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath('$.estado').value(404))
                .andExpect(jsonPath('$.error').value('No encontrado'))
                .andExpect(jsonPath('$.mensaje').value('La cuenta con id 99 no existe'))
                .andExpect(jsonPath('$.ruta').value('/cuentas/99'))
    }

    def "un id no numérico responde 400 y no 500"() {
        expect:
        mvc.perform(get('/cuentas/abc'))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath('$.mensaje').value("El parámetro 'id' tiene un valor inválido"))
    }

    def "POST nuevo responde 201 con Location"() {
        given:
        servicio.crear(_ as Cuenta) >> CompletableFuture.completedFuture(new ResultadoCreacion(cuenta, true))

        expect:
        asincrono(enviar())
                .andExpect(status().isCreated())
                .andExpect(header().string('Location', '/cuentas/1'))
                .andExpect(jsonPath('$.id').value(1))
    }

    def "POST de un número de cuenta ya registrado responde 200 con la cuenta guardada"() {
        given:
        servicio.crear(_ as Cuenta) >> CompletableFuture.completedFuture(new ResultadoCreacion(cuenta, false))

        expect:
        asincrono(enviar()).andExpect(status().isOk()).andExpect(jsonPath('$.id').value(1))
    }

    def "POST con cuerpo inválido responde 400 mencionando el campo"() {
        expect:
        mvc.perform(enviar('{"numeroCuenta":"","estado":true}'))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath('$.error').value('Solicitud inválida'))
                .andExpect(jsonPath('$.mensaje').value(org.hamcrest.Matchers.containsString('numeroCuenta: ')))
                .andExpect(jsonPath('$.mensaje').value(org.hamcrest.Matchers.containsString('clienteId: ')))
    }

    def "POST con #caso responde 400 por validación"() {
        expect:
        mvc.perform(enviar(cuerpo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath('$.mensaje').value(org.hamcrest.Matchers.containsString(campo + ': ')))

        where:
        caso              | cuerpo                                                                                          | campo
        'tipo inválido'   | '{"numeroCuenta":"1","tipo":"Otro","saldoInicial":1,"estado":true,"clienteId":1}'               | 'tipo'
        'saldo negativo'  | '{"numeroCuenta":"1","tipo":"Ahorros","saldoInicial":-1,"estado":true,"clienteId":1}'           | 'saldoInicial'
        'número no dígito'| '{"numeroCuenta":"AB1","tipo":"Ahorros","saldoInicial":1,"estado":true,"clienteId":1}'          | 'numeroCuenta'
    }

    def "POST con JSON ilegible responde 400"() {
        expect:
        mvc.perform(enviar('{no es json'))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath('$.mensaje').value('El cuerpo de la solicitud es inválido'))
    }

    def "POST duplicado responde 409"() {
        given:
        servicio.crear(_) >> CompletableFuture.failedFuture(new CuentaDuplicadaException())

        expect:
        asincrono(enviar())
                .andExpect(status().isConflict())
                .andExpect(jsonPath('$.error').value('Conflicto'))
                .andExpect(jsonPath('$.mensaje').value('Ya existe una cuenta con el mismo número de cuenta'))
    }

    def "PUT responde 200 con la cuenta actualizada"() {
        given:
        servicio.actualizar(1L, _ as Cuenta) >> CompletableFuture.completedFuture(cuenta)

        expect:
        asincrono(put('/cuentas/1').contentType(MediaType.APPLICATION_JSON).content(CUERPO))
                .andExpect(status().isOk())
                .andExpect(jsonPath('$.id').value(1))
    }

    def "PUT inexistente responde 404"() {
        given:
        servicio.actualizar(99L, _ as Cuenta) >> CompletableFuture.failedFuture(new CuentaNoEncontradaException(99L))

        expect:
        asincrono(put('/cuentas/99').contentType(MediaType.APPLICATION_JSON).content(CUERPO))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath('$.mensaje').value('La cuenta con id 99 no existe'))
    }

    def "PUT con número de cuenta de otra cuenta responde 409"() {
        given:
        servicio.actualizar(1L, _ as Cuenta) >> CompletableFuture.failedFuture(new CuentaDuplicadaException())

        expect:
        asincrono(put('/cuentas/1').contentType(MediaType.APPLICATION_JSON).content(CUERPO))
                .andExpect(status().isConflict())
    }

    def "DELETE responde 204"() {
        given:
        servicio.eliminar(1L) >> CompletableFuture.completedFuture(null)

        expect:
        asincrono(delete('/cuentas/1')).andExpect(status().isNoContent())
    }

    def "DELETE inexistente responde 404"() {
        given:
        servicio.eliminar(99L) >> CompletableFuture.failedFuture(new CuentaNoEncontradaException(99L))

        expect:
        asincrono(delete('/cuentas/99')).andExpect(status().isNotFound())
    }
}
