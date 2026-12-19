package com.banking.customerservice.aplicacion.api;

import com.banking.customerservice.aplicacion.spi.ClienteRepositorio;
import com.banking.customerservice.dominio.entidades.Cliente;
import com.banking.customerservice.dominio.excepciones.ClienteNoEncontradoException;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

@Service
public class ClienteServicioImpl implements ClienteServicio {

    private final ClienteRepositorio repositorio;
    private final TransactionOperations transaccion;
    private final Executor ejecutor;

    public ClienteServicioImpl(ClienteRepositorio repositorio, TransactionOperations transaccion,
                                @Qualifier("ejecutorAplicacion") Executor ejecutor) {
        this.repositorio = repositorio;
        this.transaccion = transaccion;
        this.ejecutor = ejecutor;
    }

    @Override
    public CompletableFuture<List<Cliente>> listar() {
        return CompletableFuture.supplyAsync(() -> transaccion.execute(estado -> repositorio.listar()), ejecutor);
    }

    @Override
    public CompletableFuture<Cliente> consultarPorId(Long id) {
        return CompletableFuture.supplyAsync(() -> transaccion.execute(estado -> repositorio
                .buscarPorId(id)
                .orElseThrow(() -> new ClienteNoEncontradoException(id))), ejecutor);
    }
}
