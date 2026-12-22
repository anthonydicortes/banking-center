package com.banking.customerservice.infraestructura.persistencia;

import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

@Entity
@Table(name = "clientes")
@PrimaryKeyJoinColumn(name = "cliente_id")
public class ClienteJpaEntity extends PersonaJpaEntity {

    private String contrasena;
    private Boolean estado;

    public String getContrasena() { return contrasena; }
    public Boolean getEstado() { return estado; }
    public void setContrasena(String contrasena) { this.contrasena = contrasena; }
    public void setEstado(Boolean estado) { this.estado = estado; }
}
