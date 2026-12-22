package com.banking.accountservice.aplicacion.api;

import com.banking.accountservice.aplicacion.spi.ClienteLocalRepositorio;
import com.banking.accountservice.aplicacion.spi.CuentaRepositorio;
import com.banking.accountservice.aplicacion.spi.MovimientoRepositorio;
import com.banking.accountservice.dominio.entidades.Cuenta;
import com.banking.accountservice.dominio.entidades.RangoFechas;
import com.banking.accountservice.dominio.excepciones.ClienteNoEncontradoException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

@Service
public class ReporteServicioImpl implements ReporteServicio {

    private final ClienteLocalRepositorio clientes;
    private final CuentaRepositorio cuentas;
    private final MovimientoRepositorio movimientos;
    private final TransactionOperations transaccion;
    private final Executor ejecutor;

    public ReporteServicioImpl(ClienteLocalRepositorio clientes, CuentaRepositorio cuentas,
                               MovimientoRepositorio movimientos, TransactionOperations transaccion,
                               @Qualifier("ejecutorAplicacion") Executor ejecutor) {
        this.clientes = clientes;
        this.cuentas = cuentas;
        this.movimientos = movimientos;
        this.transaccion = transaccion;
        this.ejecutor = ejecutor;
    }

    @Override
    public CompletableFuture<ReporteEstadoCuenta> estadoDeCuenta(Long clienteId, RangoFechas rango) {
        return CompletableFuture.supplyAsync(() -> transaccion.execute(estado -> {
            var cliente = clientes.buscarPorId(clienteId)
                    .orElseThrow(() -> new ClienteNoEncontradoException(clienteId));
            var estados = cuentas.listarPorClienteId(clienteId).stream()
                    .map(cuenta -> estadoDe(cuenta, rango))
                    .toList();
            return new ReporteEstadoCuenta(cliente, rango, estados);
        }), ejecutor);
    }

    private CuentaEstado estadoDe(Cuenta cuenta, RangoFechas rango) {
        var saldoDisponible = movimientos.buscarUltimoDeCuenta(cuenta.id())
                .map(ultimo -> ultimo.saldo())
                .orElse(cuenta.saldoInicial());
        return new CuentaEstado(cuenta, saldoDisponible,
                movimientos.listarDeCuentaEntre(cuenta.id(), rango.desde(), rango.hasta()));
    }
}
