package com.banking.accountservice.infraestructura.mensajeria;

import com.banking.accountservice.dominio.eventos.EventoCliente;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface EventoClienteMapeador {

    EventoCliente aDominio(EventoClienteMensaje mensaje);
}
