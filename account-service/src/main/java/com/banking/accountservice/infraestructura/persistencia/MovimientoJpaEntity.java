package com.banking.accountservice.infraestructura.persistencia;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "movimientos")
public class MovimientoJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long cuentaId;
    private LocalDateTime fecha;
    private String tipo;
    private BigDecimal valor;
    private BigDecimal saldo;
    private UUID claveIdempotencia;
    private Long reversaDe;

    public Long getId() { return id; }
    public Long getCuentaId() { return cuentaId; }
    public LocalDateTime getFecha() { return fecha; }
    public String getTipo() { return tipo; }
    public BigDecimal getValor() { return valor; }
    public BigDecimal getSaldo() { return saldo; }
    public UUID getClaveIdempotencia() { return claveIdempotencia; }
    public Long getReversaDe() { return reversaDe; }
    public void setReversaDe(Long reversaDe) { this.reversaDe = reversaDe; }
    public void setId(Long id) { this.id = id; }
    public void setCuentaId(Long cuentaId) { this.cuentaId = cuentaId; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public void setValor(BigDecimal valor) { this.valor = valor; }
    public void setSaldo(BigDecimal saldo) { this.saldo = saldo; }
    public void setClaveIdempotencia(UUID claveIdempotencia) { this.claveIdempotencia = claveIdempotencia; }
}
