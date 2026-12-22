package com.banking.accountservice.infraestructura.web.controladores.cuenta;

import com.banking.accountservice.aplicacion.api.CuentaServicio;
import com.banking.accountservice.infraestructura.web.controladores.cuenta.dtos.CuentaDtoMapeador;
import com.banking.accountservice.infraestructura.web.controladores.cuenta.dtos.CuentaRespuestaDto;
import com.banking.accountservice.infraestructura.web.controladores.cuenta.dtos.CuentaSolicitudDto;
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
@RequestMapping("/cuentas")
public class CuentaControlador {

    private final CuentaServicio servicio;
    private final CuentaDtoMapeador mapeador;

    public CuentaControlador(CuentaServicio servicio, CuentaDtoMapeador mapeador) {
        this.servicio = servicio;
        this.mapeador = mapeador;
    }

    @GetMapping
    public CompletableFuture<ResponseEntity<List<CuentaRespuestaDto>>> listar() {
        return servicio.listar().thenApply(cuentas -> ResponseEntity.ok(mapeador.aDto(cuentas)));
    }

    @GetMapping("/{id}")
    public CompletableFuture<ResponseEntity<CuentaRespuestaDto>> consultar(@PathVariable Long id) {
        return servicio.consultarPorId(id).thenApply(cuenta -> ResponseEntity.ok(mapeador.aDto(cuenta)));
    }

    @PostMapping
    public CompletableFuture<ResponseEntity<CuentaRespuestaDto>> crear(
            @Valid @RequestBody CuentaSolicitudDto solicitud) {
        return servicio.crear(mapeador.aDominio(solicitud)).thenApply(resultado -> {
            var dto = mapeador.aDto(resultado.cuenta());
            if (resultado.creada()) {
                return ResponseEntity.created(URI.create("/cuentas/" + dto.id())).body(dto);
            }
            return ResponseEntity.ok(dto);
        });
    }

    @PutMapping("/{id}")
    public CompletableFuture<ResponseEntity<CuentaRespuestaDto>> actualizar(
            @PathVariable Long id, @Valid @RequestBody CuentaSolicitudDto solicitud) {
        return servicio.actualizar(id, mapeador.aDominio(solicitud))
                .thenApply(cuenta -> ResponseEntity.ok(mapeador.aDto(cuenta)));
    }

    @DeleteMapping("/{id}")
    public CompletableFuture<ResponseEntity<Void>> eliminar(@PathVariable Long id) {
        return servicio.eliminar(id).thenApply(ignorado -> ResponseEntity.noContent().build());
    }
}
