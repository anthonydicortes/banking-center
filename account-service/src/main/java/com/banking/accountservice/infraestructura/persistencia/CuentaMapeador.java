package com.banking.accountservice.infraestructura.persistencia;

import com.banking.accountservice.dominio.entidades.Cuenta;
import com.banking.accountservice.dominio.entidades.TipoCuenta;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

/** Transforma entidades JPA en objetos de dominio. MapStruct genera la implementación al compilar. */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface CuentaMapeador {

    Cuenta aDominio(CuentaJpaEntity entidad);

    List<Cuenta> aDominio(List<CuentaJpaEntity> entidades);

    CuentaJpaEntity aEntidad(Cuenta cuenta);

    void actualizar(Cuenta origen, @MappingTarget CuentaJpaEntity destino);

    default TipoCuenta aTipo(String etiqueta) {
        return etiqueta == null ? null : TipoCuenta.desdeEtiqueta(etiqueta);
    }

    default String aEtiqueta(TipoCuenta tipo) {
        return tipo == null ? null : tipo.getEtiqueta();
    }
}
