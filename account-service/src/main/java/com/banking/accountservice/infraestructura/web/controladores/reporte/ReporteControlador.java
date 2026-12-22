package com.banking.accountservice.infraestructura.web.controladores.reporte;

import com.banking.accountservice.aplicacion.api.ReporteServicio;
import com.banking.accountservice.dominio.entidades.RangoFechas;
import com.banking.accountservice.dominio.excepciones.RangoFechasInvalidoException;
import com.banking.accountservice.infraestructura.web.controladores.reporte.dtos.ReporteDtoMapeador;
import com.banking.accountservice.infraestructura.web.controladores.reporte.dtos.ReporteRespuestaDto;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/reportes")
public class ReporteControlador {

    private final ReporteServicio servicio;
    private final ReporteDtoMapeador mapeador;

    public ReporteControlador(ReporteServicio servicio, ReporteDtoMapeador mapeador) {
        this.servicio = servicio;
        this.mapeador = mapeador;
    }

    /**
     * Estado de cuenta. {@code fecha} es un día ({@code 2026-12-22}) o un rango separado por coma
     * ({@code 2026-12-01,2026-12-31}); {@code cliente} es el id numérico del cliente.
     */
    @GetMapping
    public CompletableFuture<ResponseEntity<ReporteRespuestaDto>> estadoDeCuenta(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) List<LocalDate> fecha,
            @RequestParam Long cliente) {
        var rango = switch (fecha.size()) {
            case 1 -> new RangoFechas(fecha.get(0), fecha.get(0));
            case 2 -> new RangoFechas(fecha.get(0), fecha.get(1));
            default -> throw new RangoFechasInvalidoException(
                    "La fecha debe ser un día (aaaa-mm-dd) o un rango (aaaa-mm-dd,aaaa-mm-dd)");
        };
        return servicio.estadoDeCuenta(cliente, rango).thenApply(reporte -> ResponseEntity.ok(mapeador.aDto(reporte)));
    }
}
