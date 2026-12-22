package com.banking.customerservice.infraestructura.mensajeria;

import com.banking.customerservice.dominio.eventos.EventoCliente;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface EventoClienteMapeador {

    EventoClienteMensaje aMensaje(EventoCliente evento);
}
