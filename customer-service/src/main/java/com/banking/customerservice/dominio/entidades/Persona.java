package com.banking.customerservice.dominio.entidades;

import java.time.LocalDate;
import java.time.Period;

/** Datos personales de quien es cliente del banco. */
public class Persona {

    private final Long id;
    private final String nombre;
    private final String genero;
    private final LocalDate fechaNacimiento;
    private final String identificacion;
    private final String direccion;
    private final String telefono;

    public Persona(Long id, String nombre, String genero, LocalDate fechaNacimiento, String identificacion, String direccion, String telefono) {
        this.id = id;
        this.nombre = nombre;
        this.genero = genero;
        this.fechaNacimiento = fechaNacimiento;
        this.identificacion = identificacion;
        this.direccion = direccion;
        this.telefono = telefono;
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public String getGenero() { return genero; }
    public LocalDate getFechaNacimiento() { return fechaNacimiento; }

    /** Edad en años cumplidos hoy, calculada desde la fecha de nacimiento. */
    public int getEdad() {
        return Period.between(fechaNacimiento, LocalDate.now()).getYears();
    }

    public String getIdentificacion() { return identificacion; }
    public String getDireccion() { return direccion; }
    public String getTelefono() { return telefono; }
}
