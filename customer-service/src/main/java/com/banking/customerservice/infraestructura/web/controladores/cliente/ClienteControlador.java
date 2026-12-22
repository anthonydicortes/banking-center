package com.banking.customerservice.infraestructura.web.controladores.cliente;

import com.banking.customerservice.aplicacion.api.ClienteServicio;
import com.banking.customerservice.infraestructura.web.controladores.cliente.dtos.ClienteDtoMapeador;
import com.banking.customerservice.infraestructura.web.controladores.cliente.dtos.ClienteRespuestaDto;
import com.banking.customerservice.infraestructura.web.controladores.cliente.dtos.ClienteSolicitudDto;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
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

    @PostMapping
    public CompletableFuture<ResponseEntity<ClienteRespuestaDto>> crear(
            @Valid @RequestBody ClienteSolicitudDto solicitud) {
        return servicio.crear(mapeador.aDominio(solicitud)).thenApply(resultado -> {
            var dto = mapeador.aDto(resultado.cliente());
            if (resultado.creado()) {
                return ResponseEntity.created(URI.create("/clientes/" + dto.clienteId())).body(dto);
            }
            return ResponseEntity.ok(dto);
        });
    }

    @PutMapping("/{id}")
    public CompletableFuture<ResponseEntity<ClienteRespuestaDto>> actualizar(
            @PathVariable Long id, @Valid @RequestBody ClienteSolicitudDto solicitud) {
        return servicio.actualizar(id, mapeador.aDominio(solicitud))
                .thenApply(cliente -> ResponseEntity.ok(mapeador.aDto(cliente)));
    }

    @DeleteMapping("/{id}")
    public CompletableFuture<ResponseEntity<Void>> eliminar(@PathVariable Long id) {
        return servicio.eliminar(id).thenApply(ignorado -> ResponseEntity.noContent().build());
    }
}
