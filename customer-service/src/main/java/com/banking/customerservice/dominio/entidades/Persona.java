package com.banking.customerservice.dominio.entidades;

import org.springframework.util.Assert;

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
        Assert.hasText(nombre, "El nombre es obligatorio");
        Assert.hasText(genero, "El género es obligatorio");
        Assert.notNull(fechaNacimiento, "La fecha de nacimiento es obligatoria");
        Assert.isTrue(!fechaNacimiento.isAfter(LocalDate.now()), "La fecha de nacimiento no puede ser futura");
        Assert.hasText(identificacion, "La identificación es obligatoria");
        Assert.hasText(direccion, "La dirección es obligatoria");
        Assert.hasText(telefono, "El teléfono es obligatorio");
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
