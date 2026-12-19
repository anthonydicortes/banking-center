package com.banking.customerservice.infraestructura.persistencia;

import com.banking.customerservice.dominio.entidades.Cliente;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

/** Transforma entidades JPA en objetos de dominio. MapStruct genera la implementación al compilar. */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ClienteMapeador {

    Cliente aDominio(ClienteJpaEntity entidad);

    List<Cliente> aDominio(List<ClienteJpaEntity> entidades);

    ClienteJpaEntity aEntidad(Cliente cliente);

    void actualizar(Cliente origen, @MappingTarget ClienteJpaEntity destino);
}
