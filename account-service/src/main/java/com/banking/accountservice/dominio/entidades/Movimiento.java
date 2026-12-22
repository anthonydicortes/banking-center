package com.banking.accountservice.dominio.entidades;

import com.banking.accountservice.dominio.excepciones.MovimientoNoCorregibleException;
import com.banking.accountservice.dominio.excepciones.SaldoNoDisponibleException;
import org.springframework.util.Assert;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Movimiento de una cuenta; el libro de movimientos es inmutable. {@code valor} es positivo en depósitos y negativo en
 * retiros; {@code saldo} es el saldo disponible de la cuenta después del movimiento. {@code claveIdempotencia} es única:
 * impide registrar dos veces el mismo movimiento. {@code reversaDe} es el id del movimiento que este reversa (si lo es).
 */
public record Movimiento(Long id, Long cuentaId, LocalDateTime fecha, TipoMovimiento tipo, BigDecimal valor,
                         BigDecimal saldo, UUID claveIdempotencia, Long reversaDe) {

    /** Espacio de nombres fijo para derivar claves de idempotencia (UUID versión 5, basada en SHA-1). */
    private static final UUID ESPACIO_DE_NOMBRES = UUID.fromString("b4a1c2de-5f60-4a7b-9c3d-1e2f3a4b5c6d");

    public Movimiento {
        Assert.notNull(cuentaId, "La cuenta del movimiento es obligatoria");
        Assert.notNull(fecha, "La fecha del movimiento es obligatoria");
        Assert.notNull(tipo, "El tipo de movimiento es obligatorio");
        Assert.notNull(valor, "El valor del movimiento es obligatorio");
        Assert.notNull(saldo, "El saldo del movimiento es obligatorio");
        Assert.notNull(claveIdempotencia, "La clave de idempotencia es obligatoria");
        Assert.isTrue(valor.signum() != 0, "El valor del movimiento no puede ser cero");
        Assert.isTrue((valor.signum() > 0) == (tipo == TipoMovimiento.DEPOSITO),
                "El signo del valor no corresponde al tipo de movimiento");
        Assert.isTrue(saldo.signum() >= 0, "El saldo del movimiento no puede ser negativo");
        valor = valor.setScale(2, RoundingMode.HALF_UP);
        saldo = saldo.setScale(2, RoundingMode.HALF_UP);
    }

    /** Depósito inicial de una cuenta recién creada: su valor y su saldo son el saldo inicial de la cuenta. */
    public static Movimiento saldoInicial(Cuenta cuenta, LocalDateTime fecha) {
        return new Movimiento(null, cuenta.id(), fecha, TipoMovimiento.DEPOSITO, cuenta.saldoInicial(),
                cuenta.saldoInicial(), claveSaldoInicial(cuenta.numeroCuenta()), null);
    }

    /**
     * Registra un movimiento sobre una cuenta cuyo saldo disponible es {@code saldoAnterior}. El tipo lo deduce el signo
     * del valor. Lanza SaldoNoDisponibleException si el saldo resultante sería negativo.
     */
    public static Movimiento registrar(Long cuentaId, BigDecimal saldoAnterior, BigDecimal valor, LocalDateTime fecha,
                                       UUID claveIdempotencia) {
        return crear(cuentaId, saldoAnterior, valor, fecha, claveIdempotencia, null);
    }

    /**
     * Movimiento que anula a este, con valor contrario. Un movimiento de reverso no se puede corregir. Lanza
     * SaldoNoDisponibleException si el saldo resultante sería negativo.
     */
    public Movimiento reversar(BigDecimal saldoAnterior, LocalDateTime fecha, UUID claveIdempotencia) {
        Assert.notNull(id, "Solo se puede reversar un movimiento ya registrado");
        if (reversaDe != null) {
            throw new MovimientoNoCorregibleException("Un movimiento de reverso no se puede corregir");
        }
        return crear(cuentaId, saldoAnterior, valor.negate(), fecha, claveIdempotencia, id);
    }

    private static Movimiento crear(Long cuentaId, BigDecimal saldoAnterior, BigDecimal valor, LocalDateTime fecha,
                                    UUID claveIdempotencia, Long reversaDe) {
        Assert.notNull(saldoAnterior, "El saldo anterior es obligatorio");
        Assert.notNull(valor, "El valor del movimiento es obligatorio");
        Assert.isTrue(valor.signum() != 0, "El valor del movimiento no puede ser cero");
        BigDecimal saldo = saldoAnterior.add(valor);
        if (saldo.signum() < 0) {
            throw new SaldoNoDisponibleException();
        }
        TipoMovimiento tipo = valor.signum() > 0 ? TipoMovimiento.DEPOSITO : TipoMovimiento.RETIRO;
        return new Movimiento(null, cuentaId, fecha, tipo, valor, saldo, claveIdempotencia, reversaDe);
    }

    /** Clave determinista (UUID v5 sobre SHA-1) del movimiento de saldo inicial de un número de cuenta. */
    public static UUID claveSaldoInicial(String numeroCuenta) {
        return uuidV5("saldo-inicial:" + numeroCuenta);
    }

    /** Clave determinista derivada de la clave de una solicitud, para los movimientos adicionales que ella genera. */
    public static UUID claveDerivada(UUID base, String sufijo) {
        return uuidV5(base + ":" + sufijo);
    }

    private static UUID uuidV5(String nombre) {
        try {
            MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
            sha1.update(ByteBuffer.allocate(16)
                    .putLong(ESPACIO_DE_NOMBRES.getMostSignificantBits())
                    .putLong(ESPACIO_DE_NOMBRES.getLeastSignificantBits()).array());
            sha1.update(nombre.getBytes(StandardCharsets.UTF_8));
            byte[] hash = sha1.digest();
            hash[6] = (byte) ((hash[6] & 0x0f) | 0x50);
            hash[8] = (byte) ((hash[8] & 0x3f) | 0x80);
            ByteBuffer bytes = ByteBuffer.wrap(hash);
            return new UUID(bytes.getLong(), bytes.getLong());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-1 no está disponible", e);
        }
    }
}
