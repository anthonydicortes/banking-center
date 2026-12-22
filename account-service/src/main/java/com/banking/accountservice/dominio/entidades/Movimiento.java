package com.banking.accountservice.dominio.entidades;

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
 * Movimiento de una cuenta. {@code valor} es positivo para depósitos y negativo para retiros; {@code saldo} es el saldo
 * disponible de la cuenta después del movimiento. {@code claveIdempotencia} es única: impide registrar dos veces el mismo
 * movimiento.
 */
public record Movimiento(Long id, Long cuentaId, LocalDateTime fecha, TipoMovimiento tipo, BigDecimal valor,
                         BigDecimal saldo, UUID claveIdempotencia) {

    /** Espacio de nombres fijo para derivar claves de idempotencia (UUID versión 5, basada en SHA-1). */
    private static final UUID ESPACIO_DE_NOMBRES = UUID.fromString("b4a1c2de-5f60-4a7b-9c3d-1e2f3a4b5c6d");

    public Movimiento {
        Assert.notNull(cuentaId, "La cuenta del movimiento es obligatoria");
        Assert.notNull(fecha, "La fecha del movimiento es obligatoria");
        Assert.notNull(tipo, "El tipo de movimiento es obligatorio");
        Assert.notNull(valor, "El valor del movimiento es obligatorio");
        Assert.notNull(saldo, "El saldo del movimiento es obligatorio");
        Assert.notNull(claveIdempotencia, "La clave de idempotencia es obligatoria");
        valor = valor.setScale(2, RoundingMode.HALF_UP);
        saldo = saldo.setScale(2, RoundingMode.HALF_UP);
    }

    /** Depósito inicial de una cuenta recién creada: su valor y su saldo son el saldo inicial de la cuenta. */
    public static Movimiento saldoInicial(Cuenta cuenta, LocalDateTime fecha) {
        return new Movimiento(null, cuenta.id(), fecha, TipoMovimiento.DEPOSITO, cuenta.saldoInicial(),
                cuenta.saldoInicial(), claveSaldoInicial(cuenta.numeroCuenta()));
    }

    /** Clave determinista (UUID v5 sobre SHA-1) del movimiento de saldo inicial de un número de cuenta. */
    public static UUID claveSaldoInicial(String numeroCuenta) {
        try {
            MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
            sha1.update(ByteBuffer.allocate(16)
                    .putLong(ESPACIO_DE_NOMBRES.getMostSignificantBits())
                    .putLong(ESPACIO_DE_NOMBRES.getLeastSignificantBits()).array());
            sha1.update(("saldo-inicial:" + numeroCuenta).getBytes(StandardCharsets.UTF_8));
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
