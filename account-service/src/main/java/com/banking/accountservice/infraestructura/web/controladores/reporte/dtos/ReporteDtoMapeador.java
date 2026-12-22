package com.banking.accountservice.infraestructura.web.controladores.reporte.dtos;

import com.banking.accountservice.aplicacion.api.CuentaEstado;
import com.banking.accountservice.aplicacion.api.ReporteEstadoCuenta;
import com.banking.accountservice.dominio.entidades.ClienteLocal;
import com.banking.accountservice.dominio.entidades.Movimiento;
import com.banking.accountservice.dominio.entidades.TipoCuenta;
import com.banking.accountservice.dominio.entidades.TipoMovimiento;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ReporteDtoMapeador {

    @Mapping(target = "fechaInicio", source = "rango.inicio")
    @Mapping(target = "fechaFin", source = "rango.fin")
    ReporteRespuestaDto aDto(ReporteEstadoCuenta reporte);

    ClienteReporteDto aDto(ClienteLocal cliente);

    @Mapping(target = "id", source = "cuenta.id")
    @Mapping(target = "numeroCuenta", source = "cuenta.numeroCuenta")
    @Mapping(target = "tipo", source = "cuenta.tipo")
    @Mapping(target = "estado", source = "cuenta.estado")
    @Mapping(target = "saldoInicial", source = "cuenta.saldoInicial")
    @Mapping(target = "saldoDisponible", source = "saldoDisponible")
    @Mapping(target = "totalDepositos", expression = "java(estado.totalDepositos())")
    @Mapping(target = "totalRetiros", expression = "java(estado.totalRetiros())")
    CuentaReporteDto aDto(CuentaEstado estado);

    MovimientoReporteDto aDto(Movimiento movimiento);

    default String aEtiqueta(TipoCuenta tipo) {
        return tipo == null ? null : tipo.getEtiqueta();
    }

    default String aEtiqueta(TipoMovimiento tipo) {
        return tipo == null ? null : tipo.getEtiqueta();
    }
}
