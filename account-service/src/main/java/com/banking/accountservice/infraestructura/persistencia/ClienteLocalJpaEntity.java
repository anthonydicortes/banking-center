package com.banking.accountservice.infraestructura.persistencia;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "clientes_locales")
public class ClienteLocalJpaEntity {

    /** El id lo asigna customer-service: no se genera aquí. */
    @Id
    private Long clienteId;
    private String nombre;
    private boolean estado;
    private LocalDateTime fechaEvento;

    public Long getClienteId() { return clienteId; }
    public String getNombre() { return nombre; }
    public boolean isEstado() { return estado; }
    public LocalDateTime getFechaEvento() { return fechaEvento; }
    public void setClienteId(Long clienteId) { this.clienteId = clienteId; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public void setEstado(boolean estado) { this.estado = estado; }
    public void setFechaEvento(LocalDateTime fechaEvento) { this.fechaEvento = fechaEvento; }
}
