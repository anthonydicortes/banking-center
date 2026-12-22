package com.banking.accountservice.infraestructura.persistencia;

import com.banking.accountservice.dominio.entidades.ClienteLocal;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ClienteLocalMapeador {

    ClienteLocal aDominio(ClienteLocalJpaEntity entidad);

    ClienteLocalJpaEntity aEntidad(ClienteLocal cliente);
}
