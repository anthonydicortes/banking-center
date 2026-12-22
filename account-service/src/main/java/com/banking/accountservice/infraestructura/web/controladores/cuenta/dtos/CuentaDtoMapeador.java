package com.banking.accountservice.infraestructura.web.controladores.cuenta.dtos;

import com.banking.accountservice.dominio.entidades.Cuenta;
import com.banking.accountservice.dominio.entidades.TipoCuenta;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

/** Convierte el dominio en los DTO de la API. MapStruct genera la implementación al compilar. */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface CuentaDtoMapeador {

    CuentaRespuestaDto aDto(Cuenta cuenta);

    List<CuentaRespuestaDto> aDto(List<Cuenta> cuentas);

    @Mapping(target = "id", ignore = true)
    Cuenta aDominio(CuentaSolicitudDto solicitud);

    default String aEtiqueta(TipoCuenta tipo) {
        return tipo == null ? null : tipo.getEtiqueta();
    }

    default TipoCuenta aTipo(String etiqueta) {
        return etiqueta == null ? null : TipoCuenta.desdeEtiqueta(etiqueta);
    }
}
