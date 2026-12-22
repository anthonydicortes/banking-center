package com.banking.accountservice.aplicacion.api;

import com.banking.accountservice.aplicacion.spi.CuentaRepositorio;
import com.banking.accountservice.aplicacion.spi.MovimientoRepositorio;
import com.banking.accountservice.dominio.entidades.Cuenta;
import com.banking.accountservice.dominio.entidades.Movimiento;
import com.banking.accountservice.dominio.excepciones.CuentaDuplicadaException;
import com.banking.accountservice.dominio.excepciones.CuentaNoEncontradaException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

@Service
public class CuentaServicioImpl implements CuentaServicio {

    private static final Logger LOG = LoggerFactory.getLogger(CuentaServicioImpl.class);

    private final CuentaRepositorio repositorio;
    private final MovimientoRepositorio movimientos;
    private final TransactionOperations transaccion;
    private final Executor ejecutor;

    public CuentaServicioImpl(CuentaRepositorio repositorio, MovimientoRepositorio movimientos,
                              TransactionOperations transaccion,
                              @Qualifier("ejecutorAplicacion") Executor ejecutor) {
        this.repositorio = repositorio;
        this.movimientos = movimientos;
        this.transaccion = transaccion;
        this.ejecutor = ejecutor;
    }

    @Override
    public CompletableFuture<List<Cuenta>> listar() {
        return CompletableFuture.supplyAsync(() -> transaccion.execute(estado -> repositorio.listar()), ejecutor);
    }

    @Override
    public CompletableFuture<Cuenta> consultarPorId(Long id) {
        return CompletableFuture.supplyAsync(() -> transaccion.execute(estado -> repositorio
                .buscarPorId(id)
                .orElseThrow(() -> new CuentaNoEncontradaException(id))), ejecutor);
    }

    @Override
    public CompletableFuture<ResultadoCreacion> crear(Cuenta nueva) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                // Se inserta directamente: el índice único del número de cuenta rechaza la repetición.
                // La cuenta y su movimiento de saldo inicial se guardan en la misma transacción.
                return transaccion.execute(estado -> {
                    Cuenta creada = repositorio.crear(nueva);
                    registrarSaldoInicial(creada);
                    return new ResultadoCreacion(creada, true);
                });
            } catch (CuentaDuplicadaException e) {
                // La transacción del insert quedó en rollback; se consulta en una nueva para devolver lo guardado.
                return transaccion.execute(estado -> repositorio.buscarPorNumeroCuenta(nueva.numeroCuenta())
                        .map(existente -> {
                            LOG.warn("Solicitud de creación repetida: ya existe una cuenta con este número de cuenta, "
                                    + "no se crea otra: numeroCuenta={}", nueva.numeroCuenta());
                            return new ResultadoCreacion(existente, false);
                        })
                        .orElseThrow(() -> e));
            }
        }, ejecutor);
    }

    /** Registra el saldo inicial como un depósito, salvo que sea cero o que ya exista ese movimiento. */
    private void registrarSaldoInicial(Cuenta cuenta) {
        if (cuenta.saldoInicial().signum() == 0) {
            return;
        }
        Movimiento saldoInicial = Movimiento.saldoInicial(cuenta, LocalDateTime.now());
        if (movimientos.existePorClaveIdempotencia(saldoInicial.claveIdempotencia())) {
            LOG.warn("El movimiento de saldo inicial ya existe, no se crea otro: numeroCuenta={}", cuenta.numeroCuenta());
            return;
        }
        movimientos.crear(saldoInicial);
    }

    @Override
    public CompletableFuture<Cuenta> actualizar(Long id, Cuenta datos) {
        return CompletableFuture.supplyAsync(() -> transaccion.execute(estado -> {
            repositorio.buscarPorId(id).orElseThrow(() -> new CuentaNoEncontradaException(id));
            return repositorio.actualizar(new Cuenta(id, datos.numeroCuenta(), datos.tipo(), datos.saldoInicial(),
                    datos.estado(), datos.clienteId()));
        }), ejecutor);
    }

    @Override
    public CompletableFuture<Void> eliminar(Long id) {
        return CompletableFuture.runAsync(() -> transaccion.executeWithoutResult(estado -> {
            repositorio.buscarPorId(id).orElseThrow(() -> new CuentaNoEncontradaException(id));
            repositorio.eliminar(id);
        }), ejecutor);
    }
}
