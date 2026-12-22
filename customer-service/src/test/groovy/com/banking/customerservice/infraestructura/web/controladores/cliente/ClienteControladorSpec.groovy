package com.banking.customerservice.infraestructura.web.controladores.cliente

import com.banking.customerservice.aplicacion.api.ClienteServicio
import com.banking.customerservice.dominio.entidades.Cliente
import com.banking.customerservice.infraestructura.excepciones.ManejadorExcepciones
import com.banking.customerservice.aplicacion.api.ResultadoCreacion
import com.banking.customerservice.dominio.excepciones.ClienteDuplicadoException
import com.banking.customerservice.dominio.excepciones.ClienteNoEncontradoException
import org.springframework.http.MediaType
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean
import java.util.concurrent.CompletableFuture
import com.banking.customerservice.infraestructura.web.controladores.cliente.dtos.ClienteDtoMapeador
import org.mapstruct.factory.Mappers
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.MvcResult
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import java.time.LocalDate
import spock.lang.Specification

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*

class ClienteControladorSpec extends Specification {

    ClienteServicio servicio = Mock()
    MockMvc mvc = MockMvcBuilders.standaloneSetup(new ClienteControlador(servicio, Mappers.getMapper(ClienteDtoMapeador)))
            .setControllerAdvice(new ManejadorExcepciones())
            .setValidator(validador())
            .build()

    Cliente jose = new Cliente(1L, 'Jose Lema', 'Masculino', LocalDate.of(1990, 5, 15), '1700000001', 'Otavalo sn y principal',
            '098254785', '1234', true)

    static LocalValidatorFactoryBean validador() {
        def v = new LocalValidatorFactoryBean()
        v.afterPropertiesSet()
        v
    }

    static final String CUERPO = '''{"nombre":"Jose Lema","genero":"Masculino","fechaNacimiento":"1990-05-15",
        "identificacion":"1700000001","direccion":"Otavalo sn y principal","telefono":"098254785",
        "contrasena":"1234","estado":true}'''

    private def asincrono(def peticion) {
        MvcResult r = mvc.perform(peticion).andExpect(request().asyncStarted()).andReturn()
        mvc.perform(asyncDispatch(r))
    }

    private def enviar(String cuerpo = CUERPO) {
        post('/clientes').contentType(MediaType.APPLICATION_JSON).content(cuerpo)
    }

    private def ejecutar(String ruta) {
        MvcResult asincrono = mvc.perform(get(ruta)).andExpect(request().asyncStarted()).andReturn()
        mvc.perform(asyncDispatch(asincrono))
    }

    def "CU-02: GET /clientes responde 200 con la lista sin exponer la contraseña (RN-03)"() {
        given:
        servicio.listar() >> CompletableFuture.completedFuture([jose])

        expect:
        ejecutar('/clientes')
                .andExpect(status().isOk())
                .andExpect(jsonPath('$[0].clienteId').value(1))
                .andExpect(jsonPath('$[0].nombre').value('Jose Lema'))
                .andExpect(jsonPath('$[0].estado').value(true))
                .andExpect(jsonPath('$[0].contrasena').doesNotExist())
    }

    def "CU-03: GET /clientes/{id} responde 200 con el cliente"() {
        given:
        servicio.consultarPorId(1L) >> CompletableFuture.completedFuture(jose)

        expect:
        ejecutar('/clientes/1')
                .andExpect(status().isOk())
                .andExpect(jsonPath('$.identificacion').value('1700000001'))
                .andExpect(jsonPath('$.contrasena').doesNotExist())
    }

    def "RN-04: GET /clientes/{id} inexistente responde 404 con el cuerpo de error en español"() {
        given:
        servicio.consultarPorId(99L) >> CompletableFuture.failedFuture(new ClienteNoEncontradoException(99L))

        expect:
        ejecutar('/clientes/99')
                .andExpect(status().isNotFound())
                .andExpect(jsonPath('$.estado').value(404))
                .andExpect(jsonPath('$.error').value('No encontrado'))
                .andExpect(jsonPath('$.mensaje').value('El cliente con id 99 no existe'))
                .andExpect(jsonPath('$.ruta').value('/clientes/99'))
    }

    def "un id no numérico responde 400 y no 500"() {
        expect:
        mvc.perform(get('/clientes/abc'))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath('$.mensaje').value("El parámetro 'id' tiene un valor inválido"))
    }

    def "POST nuevo responde 201 con Location y sin contraseña"() {
        given:
        servicio.crear(_ as Cliente) >> CompletableFuture.completedFuture(new ResultadoCreacion(jose, true))

        expect:
        asincrono(enviar())
                .andExpect(status().isCreated())
                .andExpect(header().string('Location', '/clientes/1'))
                .andExpect(jsonPath('$.clienteId').value(1))
                .andExpect(jsonPath('$.contrasena').doesNotExist())
    }

    def "POST de una identificación ya registrada responde 200 con el cliente guardado"() {
        given:
        servicio.crear(_ as Cliente) >> CompletableFuture.completedFuture(new ResultadoCreacion(jose, false))

        expect:
        asincrono(enviar()).andExpect(status().isOk()).andExpect(jsonPath('$.clienteId').value(1))
    }

    def "POST con cuerpo inválido responde 400 mencionando el campo"() {
        expect:
        mvc.perform(enviar('{"nombre":"","estado":true}'))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath('$.error').value('Solicitud inválida'))
                .andExpect(jsonPath('$.mensaje').value(org.hamcrest.Matchers.containsString('nombre: ')))
                .andExpect(jsonPath('$.mensaje').value(org.hamcrest.Matchers.containsString('identificacion: ')))
    }

    def "POST con JSON ilegible responde 400"() {
        expect:
        mvc.perform(enviar('{no es json'))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath('$.mensaje').value('El cuerpo de la solicitud es inválido'))
    }

    def "POST duplicado responde 409"() {
        given:
        servicio.crear(_) >> CompletableFuture.failedFuture(new ClienteDuplicadoException())

        expect:
        asincrono(enviar())
                .andExpect(status().isConflict())
                .andExpect(jsonPath('$.error').value('Conflicto'))
    }

    def "PUT responde 200 con el cliente actualizado"() {
        given:
        servicio.actualizar(1L, _ as Cliente) >> CompletableFuture.completedFuture(jose)

        expect:
        asincrono(put('/clientes/1').contentType(MediaType.APPLICATION_JSON).content(CUERPO))
                .andExpect(status().isOk())
                .andExpect(jsonPath('$.clienteId').value(1))
                .andExpect(jsonPath('$.contrasena').doesNotExist())
    }

    def "PUT inexistente responde 404"() {
        given:
        servicio.actualizar(99L, _ as Cliente) >> CompletableFuture.failedFuture(new ClienteNoEncontradoException(99L))

        expect:
        asincrono(put('/clientes/99').contentType(MediaType.APPLICATION_JSON).content(CUERPO))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath('$.mensaje').value('El cliente con id 99 no existe'))
    }

    def "DELETE responde 204"() {
        given:
        servicio.eliminar(1L) >> CompletableFuture.completedFuture(null)

        expect:
        asincrono(delete('/clientes/1')).andExpect(status().isNoContent())
    }

    def "DELETE inexistente responde 404"() {
        given:
        servicio.eliminar(99L) >> CompletableFuture.failedFuture(new ClienteNoEncontradoException(99L))

        expect:
        asincrono(delete('/clientes/99')).andExpect(status().isNotFound())
    }
}
