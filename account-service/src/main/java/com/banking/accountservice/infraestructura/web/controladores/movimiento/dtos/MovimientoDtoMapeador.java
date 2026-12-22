package com.banking.accountservice.infraestructura.web.controladores.movimiento.dtos;

import com.banking.accountservice.aplicacion.api.MovimientoDetalle;
import com.banking.accountservice.dominio.entidades.TipoMovimiento;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

/** Convierte el modelo de lectura en el DTO de la API. MapStruct genera la implementación al compilar. */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface MovimientoDtoMapeador {

    @Mapping(target = "id", source = "movimiento.id")
    @Mapping(target = "cuentaId", source = "movimiento.cuentaId")
    @Mapping(target = "numeroCuenta", source = "numeroCuenta")
    @Mapping(target = "fecha", source = "movimiento.fecha")
    @Mapping(target = "tipo", source = "movimiento.tipo")
    @Mapping(target = "valor", source = "movimiento.valor")
    @Mapping(target = "saldo", source = "movimiento.saldo")
    @Mapping(target = "reversaDe", source = "movimiento.reversaDe")
    MovimientoRespuestaDto aDto(MovimientoDetalle detalle);

    List<MovimientoRespuestaDto> aDto(List<MovimientoDetalle> detalles);

    default String aEtiqueta(TipoMovimiento tipo) {
        return tipo == null ? null : tipo.getEtiqueta();
    }
}
