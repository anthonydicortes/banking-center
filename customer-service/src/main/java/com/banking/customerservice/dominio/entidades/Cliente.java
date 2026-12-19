package com.banking.customerservice.dominio.entidades;

import java.time.LocalDate;

/** Persona que tiene una relación con el banco; {@code id} es su clave primaria y {@code clienteId} su identificador de negocio. */
public class Cliente extends Persona {

    private final String clienteId;
    private final String contrasena;
    private final boolean estado;

    public Cliente(Long id, String nombre, String genero, LocalDate fechaNacimiento, String identificacion, String direccion,
                   String telefono, String clienteId, String contrasena, boolean estado) {
        super(id, nombre, genero, fechaNacimiento, identificacion, direccion, telefono);
        this.clienteId = clienteId;
        this.contrasena = contrasena;
        this.estado = estado;
    }

    public String getClienteId() { return clienteId; }
    public String getContrasena() { return contrasena; }
    public boolean isEstado() { return estado; }
}
