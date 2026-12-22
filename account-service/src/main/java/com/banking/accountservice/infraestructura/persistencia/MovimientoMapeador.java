package com.banking.accountservice.infraestructura.persistencia;

import com.banking.accountservice.dominio.entidades.Movimiento;
import com.banking.accountservice.dominio.entidades.TipoMovimiento;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

/** Transforma entidades JPA de movimiento en objetos de dominio y al revés. MapStruct genera la implementación. */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface MovimientoMapeador {

    Movimiento aDominio(MovimientoJpaEntity entidad);

    MovimientoJpaEntity aEntidad(Movimiento movimiento);

    default TipoMovimiento aTipo(String etiqueta) {
        return etiqueta == null ? null : TipoMovimiento.desdeEtiqueta(etiqueta);
    }

    default String aEtiqueta(TipoMovimiento tipo) {
        return tipo == null ? null : tipo.getEtiqueta();
    }
}
