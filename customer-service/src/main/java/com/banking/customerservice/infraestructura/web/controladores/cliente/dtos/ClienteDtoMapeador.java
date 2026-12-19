package com.banking.customerservice.infraestructura.web.controladores.cliente.dtos;

import com.banking.customerservice.dominio.entidades.Cliente;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

/** Convierte el dominio en los DTO de la API. MapStruct genera la implementación al compilar. */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ClienteDtoMapeador {

    ClienteRespuestaDto aDto(Cliente cliente);

    List<ClienteRespuestaDto> aDto(List<Cliente> clientes);

    @Mapping(target = "id", ignore = true)
    Cliente aDominio(ClienteSolicitudDto solicitud);
}
