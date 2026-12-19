package com.banking.customerservice.infraestructura.web.controladores.cliente;

import com.banking.customerservice.aplicacion.api.ClienteServicio;
import com.banking.customerservice.infraestructura.web.controladores.cliente.dtos.ClienteDtoMapeador;
import com.banking.customerservice.infraestructura.web.controladores.cliente.dtos.ClienteRespuestaDto;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/clientes")
public class ClienteControlador {

    private final ClienteServicio servicio;
    private final ClienteDtoMapeador mapeador;

    public ClienteControlador(ClienteServicio servicio, ClienteDtoMapeador mapeador) {
        this.servicio = servicio;
        this.mapeador = mapeador;
    }

    @GetMapping
    public CompletableFuture<ResponseEntity<List<ClienteRespuestaDto>>> listar() {
        return servicio.listar().thenApply(clientes -> ResponseEntity.ok(mapeador.aDto(clientes)));
    }

    @GetMapping("/{id}")
    public CompletableFuture<ResponseEntity<ClienteRespuestaDto>> consultar(@PathVariable Long id) {
        return servicio.consultarPorId(id).thenApply(cliente -> ResponseEntity.ok(mapeador.aDto(cliente)));
    }
}
