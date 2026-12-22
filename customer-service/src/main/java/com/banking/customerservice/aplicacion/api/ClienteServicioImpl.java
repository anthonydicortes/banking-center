package com.banking.customerservice.aplicacion.api;

import com.banking.customerservice.aplicacion.spi.ClienteRepositorio;
import com.banking.customerservice.dominio.entidades.Cliente;
import com.banking.customerservice.dominio.excepciones.ClienteDuplicadoException;
import com.banking.customerservice.dominio.excepciones.ClienteNoEncontradoException;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

@Service
public class ClienteServicioImpl implements ClienteServicio {

    private static final Logger LOG = LoggerFactory.getLogger(ClienteServicioImpl.class);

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

    @Override
    public CompletableFuture<ResultadoCreacion> crear(Cliente nuevo) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                // Se inserta directamente: el índice único de la identificación rechaza la repetición.
                return transaccion.execute(estado -> new ResultadoCreacion(repositorio.crear(nuevo), true));
            } catch (ClienteDuplicadoException e) {
                // La transacción del insert quedó en rollback; se consulta en una nueva para devolver lo guardado.
                return transaccion.execute(estado -> repositorio.buscarPorIdentificacion(nuevo.getIdentificacion())
                        .map(existente -> {
                            LOG.warn("Solicitud de creación repetida: ya existe un cliente con esta identificación, "
                                    + "no se crea otro: identificacion={}", nuevo.getIdentificacion());
                            return new ResultadoCreacion(existente, false);
                        })
                        .orElseThrow(() -> e));
            }
        }, ejecutor);
    }

    @Override
    public CompletableFuture<Cliente> actualizar(Long id, Cliente datos) {
        return CompletableFuture.supplyAsync(() -> transaccion.execute(estado -> {
            repositorio.buscarPorId(id).orElseThrow(() -> new ClienteNoEncontradoException(id));
            return repositorio.actualizar(new Cliente(id, datos.getNombre(), datos.getGenero(),
                    datos.getFechaNacimiento(), datos.getIdentificacion(), datos.getDireccion(), datos.getTelefono(),
                    datos.getContrasena(), datos.getEstado()));
        }), ejecutor);
    }

    @Override
    public CompletableFuture<Void> eliminar(Long id) {
        return CompletableFuture.runAsync(() -> transaccion.executeWithoutResult(estado -> {
            repositorio.buscarPorId(id).orElseThrow(() -> new ClienteNoEncontradoException(id));
            repositorio.eliminar(id);
        }), ejecutor);
    }
}
