package com.banking.accountservice.infraestructura.web.controladores.reporte

import com.banking.accountservice.aplicacion.api.CuentaEstado
import com.banking.accountservice.aplicacion.api.ReporteEstadoCuenta
import com.banking.accountservice.aplicacion.api.ReporteServicio
import com.banking.accountservice.dominio.entidades.ClienteLocal
import com.banking.accountservice.dominio.entidades.Cuenta
import com.banking.accountservice.dominio.entidades.Movimiento
import com.banking.accountservice.dominio.entidades.RangoFechas
import com.banking.accountservice.dominio.entidades.TipoCuenta
import com.banking.accountservice.dominio.entidades.TipoMovimiento
import com.banking.accountservice.dominio.excepciones.ClienteNoEncontradoException
import com.banking.accountservice.infraestructura.excepciones.ManejadorExcepciones
import com.banking.accountservice.infraestructura.web.controladores.reporte.dtos.ReporteDtoMapeador
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.CompletableFuture
import org.mapstruct.factory.Mappers
import org.springframework.format.support.DefaultFormattingConversionService
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.MvcResult
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import spock.lang.Specification

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*

class ReporteControladorSpec extends Specification {

    ReporteServicio servicio = Mock()
    MockMvc mvc = MockMvcBuilders.standaloneSetup(new ReporteControlador(servicio, Mappers.getMapper(ReporteDtoMapeador)))
            .setControllerAdvice(new ManejadorExcepciones())
            .setConversionService(new DefaultFormattingConversionService())
            .setMessageConverters(new MappingJackson2HttpMessageConverter(Jackson2ObjectMapperBuilder.json().featuresToDisable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS).build()))
            .build()

    def rango = new RangoFechas(LocalDate.of(2022, 2, 1), LocalDate.of(2022, 2, 28))
    def movimiento = new Movimiento(2L, 10L, LocalDateTime.of(2022, 2, 10, 9, 0), TipoMovimiento.RETIRO,
            new BigDecimal('-575.00'), new BigDecimal('1425.00'), UUID.randomUUID(), null)
    def reporte = new ReporteEstadoCuenta(new ClienteLocal(1L, 'Jose Lema', true, LocalDateTime.of(2000, 1, 1, 0, 0)), rango,
            [new CuentaEstado(new Cuenta(10L, '478758', TipoCuenta.AHORROS, new BigDecimal('2000'), true, 1L),
                    new BigDecimal('1425.00'), [movimiento])])

    private def asincrono(def peticion) {
        MvcResult r = mvc.perform(peticion).andExpect(request().asyncStarted()).andReturn()
        mvc.perform(asyncDispatch(r))
    }

    def "F4: GET /reportes con rango y cliente responde 200 con cuentas, saldos y movimientos"() {
        given:
        servicio.estadoDeCuenta(1L, rango) >> CompletableFuture.completedFuture(reporte)

        expect:
        asincrono(get('/reportes').param('fecha', '2022-02-01,2022-02-28').param('cliente', '1'))
                .andExpect(status().isOk())
                .andExpect(jsonPath('$.cliente.nombre').value('Jose Lema'))
                .andExpect(jsonPath('$.fechaInicio').value('2022-02-01'))
                .andExpect(jsonPath('$.fechaFin').value('2022-02-28'))
                .andExpect(jsonPath('$.cuentas[0].numeroCuenta').value('478758'))
                .andExpect(jsonPath('$.cuentas[0].tipo').value('Ahorros'))
                .andExpect(jsonPath('$.cuentas[0].saldoDisponible').value(1425.0d))
                .andExpect(jsonPath('$.cuentas[0].totalRetiros').value(-575.0d))
                .andExpect(jsonPath('$.cuentas[0].movimientos[0].tipo').value('Retiro'))
                .andExpect(jsonPath('$.cuentas[0].movimientos[0].saldo').value(1425.0d))
    }

    def "F4: una sola fecha se toma como un rango de un día"() {
        given:
        def dia = new RangoFechas(LocalDate.of(2022, 2, 10), LocalDate.of(2022, 2, 10))

        when:
        asincrono(get('/reportes').param('fecha', '2022-02-10').param('cliente', '1')).andExpect(status().isOk())

        then:
        1 * servicio.estadoDeCuenta(1L, dia) >> CompletableFuture.completedFuture(reporte)
    }

    def "F4: cliente inexistente responde 404 con mensaje en español"() {
        given:
        servicio.estadoDeCuenta(99L, _) >> CompletableFuture.failedFuture(new ClienteNoEncontradoException(99L))

        expect:
        asincrono(get('/reportes').param('fecha', '2022-02-01').param('cliente', '99'))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath('$.error').value('No encontrado'))
                .andExpect(jsonPath('$.mensaje').value('El cliente con id 99 no existe'))
    }

    def "F4: solicitudes mal formadas responden 400 sin llamar al servicio"() {
        expect:
        mvc.perform(get('/reportes').param('fecha', fecha).param('cliente', cliente))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath('$.error').value('Solicitud inválida'))
                .andExpect(jsonPath('$.mensaje').value(mensaje))

        where:
        fecha                                  | cliente || mensaje
        '2022-03-01,2022-02-01'                | '1'     || 'La fecha inicial no puede ser posterior a la final'
        '2022-01-01,2022-01-02,2022-01-03'     | '1'     || 'La fecha debe ser un día (aaaa-mm-dd) o un rango (aaaa-mm-dd,aaaa-mm-dd)'
        'ayer'                                 | '1'     || "El parámetro 'fecha' tiene un valor inválido"
        '2022-02-01'                           | 'abc'   || "El parámetro 'cliente' tiene un valor inválido"
    }

    def "F4: faltar un parámetro responde 400"() {
        expect:
        mvc.perform(get('/reportes').param('cliente', '1'))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath('$.mensaje').value("Falta el parámetro 'fecha'"))
        mvc.perform(get('/reportes').param('fecha', '2022-02-01'))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath('$.mensaje').value("Falta el parámetro 'cliente'"))
    }
}
