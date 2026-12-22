package com.banking.accountservice.infraestructura.web.controladores.movimiento;

import com.banking.accountservice.aplicacion.api.MovimientoServicio;
import com.banking.accountservice.infraestructura.web.controladores.movimiento.dtos.MovimientoCorreccionDto;
import com.banking.accountservice.infraestructura.web.controladores.movimiento.dtos.MovimientoDtoMapeador;
import com.banking.accountservice.infraestructura.web.controladores.movimiento.dtos.MovimientoRespuestaDto;
import com.banking.accountservice.infraestructura.web.controladores.movimiento.dtos.MovimientoSolicitudDto;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/movimientos")
public class MovimientoControlador {

    private static final String ENCABEZADO_IDEMPOTENCIA = "Idempotency-Key";

    private final MovimientoServicio servicio;
    private final MovimientoDtoMapeador mapeador;

    public MovimientoControlador(MovimientoServicio servicio, MovimientoDtoMapeador mapeador) {
        this.servicio = servicio;
        this.mapeador = mapeador;
    }

    @GetMapping
    public CompletableFuture<ResponseEntity<List<MovimientoRespuestaDto>>> listar() {
        return servicio.listar().thenApply(movimientos -> ResponseEntity.ok(mapeador.aDto(movimientos)));
    }

    @GetMapping("/{id}")
    public CompletableFuture<ResponseEntity<MovimientoRespuestaDto>> consultar(@PathVariable Long id) {
        return servicio.consultarPorId(id).thenApply(movimiento -> ResponseEntity.ok(mapeador.aDto(movimiento)));
    }

    @PostMapping
    public CompletableFuture<ResponseEntity<MovimientoRespuestaDto>> registrar(
            @RequestHeader(ENCABEZADO_IDEMPOTENCIA) UUID claveIdempotencia,
            @Valid @RequestBody MovimientoSolicitudDto solicitud) {
        return servicio.registrar(solicitud.numeroCuenta(), solicitud.valor(), claveIdempotencia)
                .thenApply(resultado -> {
                    var dto = mapeador.aDto(resultado.movimiento());
                    if (resultado.creado()) {
                        return ResponseEntity.created(URI.create("/movimientos/" + dto.id())).body(dto);
                    }
                    return ResponseEntity.ok(dto);
                });
    }

    @PutMapping("/{id}")
    public CompletableFuture<ResponseEntity<MovimientoRespuestaDto>> corregir(
            @PathVariable Long id, @RequestHeader(ENCABEZADO_IDEMPOTENCIA) UUID claveIdempotencia,
            @Valid @RequestBody MovimientoCorreccionDto solicitud) {
        return servicio.corregir(id, solicitud.valor(), claveIdempotencia)
                .thenApply(movimiento -> ResponseEntity.ok(mapeador.aDto(movimiento)));
    }
}
