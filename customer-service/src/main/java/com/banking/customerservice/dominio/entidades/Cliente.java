package com.banking.customerservice.dominio.entidades;

import org.springframework.util.Assert;

import java.time.LocalDate;

/** Persona que tiene una relación con el banco; su {@code clienteId} es el id numérico compartido con Persona. */
public class Cliente extends Persona {

    private final String contrasena;
    private final Boolean estado;

    public Cliente(Long id, String nombre, String genero, LocalDate fechaNacimiento, String identificacion, String direccion,
                   String telefono, String contrasena, Boolean estado) {
        super(id, nombre, genero, fechaNacimiento, identificacion, direccion, telefono);
        Assert.hasText(contrasena, "La contraseña es obligatoria");
        Assert.notNull(estado, "El estado es obligatorio");
        this.contrasena = contrasena;
        this.estado = estado;
    }

    /** El clienteId es el mismo id de Persona: lo genera la base de datos. */
    public Long getClienteId() { return getId(); }
    public String getContrasena() { return contrasena; }
    public Boolean getEstado() { return estado; }
}
