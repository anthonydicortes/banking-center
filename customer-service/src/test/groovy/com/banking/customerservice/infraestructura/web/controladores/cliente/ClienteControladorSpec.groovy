package com.banking.customerservice.infraestructura.web.controladores.cliente

import com.banking.customerservice.aplicacion.api.ClienteServicio
import com.banking.customerservice.dominio.entidades.Cliente
import com.banking.customerservice.infraestructura.excepciones.ManejadorExcepciones
import com.banking.customerservice.dominio.excepciones.ClienteNoEncontradoException
import java.util.concurrent.CompletableFuture
import com.banking.customerservice.infraestructura.web.controladores.cliente.dtos.ClienteDtoMapeador
import org.mapstruct.factory.Mappers
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.MvcResult
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import java.time.LocalDate
import spock.lang.Specification

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*

class ClienteControladorSpec extends Specification {

    ClienteServicio servicio = Mock()
    MockMvc mvc = MockMvcBuilders.standaloneSetup(new ClienteControlador(servicio, Mappers.getMapper(ClienteDtoMapeador)))
            .setControllerAdvice(new ManejadorExcepciones())
            .build()

    Cliente jose = new Cliente(1L, 'Jose Lema', 'Masculino', LocalDate.of(1990, 5, 15), '1700000001', 'Otavalo sn y principal',
            '098254785', 'jose.lema', '1234', true)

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
                .andExpect(jsonPath('$[0].id').value(1))
                .andExpect(jsonPath('$[0].clienteId').value('jose.lema'))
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
}
