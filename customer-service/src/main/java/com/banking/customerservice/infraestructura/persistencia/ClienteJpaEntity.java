package com.banking.customerservice.infraestructura.persistencia;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "clientes")
public class ClienteJpaEntity extends PersonaJpaEntity {

    private String clienteId;
    private String contrasena;
    private Boolean estado;

    public String getClienteId() { return clienteId; }
    public String getContrasena() { return contrasena; }
    public Boolean getEstado() { return estado; }
}
