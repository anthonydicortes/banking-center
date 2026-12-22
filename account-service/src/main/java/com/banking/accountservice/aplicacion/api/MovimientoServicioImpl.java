package com.banking.accountservice.aplicacion.api;

import com.banking.accountservice.aplicacion.spi.CuentaRepositorio;
import com.banking.accountservice.aplicacion.spi.MovimientoRepositorio;
import com.banking.accountservice.dominio.entidades.Cuenta;
import com.banking.accountservice.dominio.entidades.Movimiento;
import com.banking.accountservice.dominio.excepciones.CuentaNoEncontradaException;
import com.banking.accountservice.dominio.excepciones.MovimientoDuplicadoException;
import com.banking.accountservice.dominio.excepciones.MovimientoNoCorregibleException;
import com.banking.accountservice.dominio.excepciones.MovimientoNoEncontradoException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

@Service
public class MovimientoServicioImpl implements MovimientoServicio {

    private static final Logger LOG = LoggerFactory.getLogger(MovimientoServicioImpl.class);

    private final MovimientoRepositorio movimientos;
    private final CuentaRepositorio cuentas;
    private final TransactionOperations transaccion;
    private final Executor ejecutor;
    private final Clock reloj;

    public MovimientoServicioImpl(MovimientoRepositorio movimientos, CuentaRepositorio cuentas,
                                  TransactionOperations transaccion,
                                  @Qualifier("ejecutorAplicacion") Executor ejecutor, Clock reloj) {
        this.movimientos = movimientos;
        this.cuentas = cuentas;
        this.transaccion = transaccion;
        this.ejecutor = ejecutor;
        this.reloj = reloj;
    }

    @Override
    public CompletableFuture<List<MovimientoDetalle>> listar() {
        return CompletableFuture.supplyAsync(() -> transaccion.execute(estado -> {
            Map<Long, String> numeros = cuentas.listar().stream()
                    .collect(Collectors.toMap(Cuenta::id, Cuenta::numeroCuenta));
            return movimientos.listar().stream()
                    .map(m -> new MovimientoDetalle(m, numeros.get(m.cuentaId())))
                    .toList();
        }), ejecutor);
    }

    @Override
    public CompletableFuture<MovimientoDetalle> consultarPorId(Long id) {
        return CompletableFuture.supplyAsync(() -> transaccion.execute(estado -> {
            Movimiento movimiento = movimientos.buscarPorId(id).orElseThrow(() -> new MovimientoNoEncontradoException(id));
            return detallar(movimiento);
        }), ejecutor);
    }

    @Override
    public CompletableFuture<ResultadoMovimiento> registrar(String numeroCuenta, BigDecimal valor, UUID clave) {
        return CompletableFuture.supplyAsync(() -> {
            var resultado = transaccion.execute(estado -> {
                // Se bloquea la cuenta: dos solicitudes simultáneas no pueden dejar el saldo negativo ni repetir la clave.
                Cuenta cuenta = cuentas.buscarPorNumeroCuentaParaActualizar(numeroCuenta)
                        .orElseThrow(() -> new CuentaNoEncontradaException(numeroCuenta));
                var existente = movimientos.buscarPorClaveIdempotencia(clave);
                if (existente.isPresent()) {
                    return repeticion(existente.get(), cuenta);
                }
                Movimiento nuevo = Movimiento.registrar(cuenta.id(), saldoDisponible(cuenta), valor,
                        LocalDateTime.now(reloj), clave);
                return new ResultadoMovimiento(
                        new MovimientoDetalle(movimientos.crear(nuevo), cuenta.numeroCuenta()), true);
            });
            if (resultado.creado()) {
                var m = resultado.movimiento().movimiento();
                LOG.info("Movimiento registrado: movimientoId={}, cuentaId={}, tipo={}", m.id(), m.cuentaId(),
                        m.tipo().getEtiqueta());
            }
            return resultado;
        }, ejecutor);
    }

    @Override
    public CompletableFuture<MovimientoDetalle> corregir(Long id, BigDecimal nuevoValor, UUID clave) {
        return CompletableFuture.supplyAsync(() -> {
            var repetido = new boolean[1];
            var detalle = transaccion.execute(estado -> {
                Movimiento original = movimientos.buscarPorId(id).orElseThrow(() -> new MovimientoNoEncontradoException(id));
                Cuenta cuenta = cuentas.buscarPorIdParaActualizar(original.cuentaId())
                        .orElseThrow(() -> new CuentaNoEncontradaException(original.cuentaId()));
                var existente = movimientos.buscarPorClaveIdempotencia(clave);
                if (existente.isPresent()) {
                    repetido[0] = true;
                    return repeticion(existente.get(), cuenta).movimiento();
                }
                if (movimientos.existeReversaDe(id)) {
                    throw new MovimientoNoCorregibleException("El movimiento ya fue corregido");
                }
                LocalDateTime ahora = LocalDateTime.now(reloj);
                Movimiento reverso = original.reversar(saldoDisponible(cuenta), ahora,
                        Movimiento.claveDerivada(clave, "reverso"));
                Movimiento corregido = Movimiento.registrar(cuenta.id(), reverso.saldo(), nuevoValor, ahora, clave);
                movimientos.crear(reverso);
                return new MovimientoDetalle(movimientos.crear(corregido), cuenta.numeroCuenta());
            });
            if (!repetido[0]) {
                LOG.info("Movimiento corregido por reverso: movimientoId={}, nuevoMovimientoId={}, cuentaId={}", id,
                        detalle.movimiento().id(), detalle.movimiento().cuentaId());
            }
            return detalle;
        }, ejecutor);
    }

    /** El saldo disponible es el saldo del último movimiento; sin movimientos, el saldo inicial de la cuenta. */
    private BigDecimal saldoDisponible(Cuenta cuenta) {
        return movimientos.buscarUltimoDeCuenta(cuenta.id()).map(Movimiento::saldo).orElse(cuenta.saldoInicial());
    }

    private ResultadoMovimiento repeticion(Movimiento existente, Cuenta cuenta) {
        if (!existente.cuentaId().equals(cuenta.id())) {
            throw new MovimientoDuplicadoException();
        }
        LOG.warn("Solicitud de movimiento repetida: ya existe un movimiento con esta clave de idempotencia, no se crea "
                + "otro: claveIdempotencia={}", existente.claveIdempotencia());
        return new ResultadoMovimiento(new MovimientoDetalle(existente, cuenta.numeroCuenta()), false);
    }

    private MovimientoDetalle detallar(Movimiento movimiento) {
        String numero = cuentas.buscarPorId(movimiento.cuentaId()).map(Cuenta::numeroCuenta)
                .orElseThrow(() -> new CuentaNoEncontradaException(movimiento.cuentaId()));
        return new MovimientoDetalle(movimiento, numero);
    }
}
