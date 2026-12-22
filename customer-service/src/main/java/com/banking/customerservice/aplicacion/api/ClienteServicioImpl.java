package com.banking.customerservice.aplicacion.api;

import com.banking.customerservice.aplicacion.spi.ClienteEventoPublicador;
import com.banking.customerservice.aplicacion.spi.ClienteRepositorio;
import com.banking.customerservice.dominio.entidades.Cliente;
import com.banking.customerservice.dominio.excepciones.ClienteDuplicadoException;
import com.banking.customerservice.dominio.eventos.EventoCliente;
import com.banking.customerservice.dominio.eventos.TipoEventoCliente;
import com.banking.customerservice.dominio.excepciones.ClienteNoEncontradoException;
import java.time.Clock;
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
public class ClienteServicioImpl implements ClienteServicio {

    private static final Logger LOG = LoggerFactory.getLogger(ClienteServicioImpl.class);

    private final ClienteRepositorio repositorio;
    private final TransactionOperations transaccion;
    private final Executor ejecutor;
    private final ClienteEventoPublicador publicador;
    private final Clock reloj;

    public ClienteServicioImpl(ClienteRepositorio repositorio, TransactionOperations transaccion,
                                @Qualifier("ejecutorAplicacion") Executor ejecutor,
                                ClienteEventoPublicador publicador, Clock reloj) {
        this.repositorio = repositorio;
        this.transaccion = transaccion;
        this.ejecutor = ejecutor;
        this.publicador = publicador;
        this.reloj = reloj;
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
            var resultado = crearOConsultar(nuevo);
            if (resultado.creado()) {
                LOG.info("Cliente creado: clienteId={}", resultado.cliente().getClienteId());
                publicar(TipoEventoCliente.CREADO, resultado.cliente());
            }
            return resultado;
        }, ejecutor);
    }

    private ResultadoCreacion crearOConsultar(Cliente nuevo) {
        try {
            // Se inserta directamente: el índice único de la identificación rechaza la repetición.
            return transaccion.execute(estado -> new ResultadoCreacion(repositorio.crear(nuevo), true));
        } catch (ClienteDuplicadoException e) {
            // La transacción del insert quedó en rollback; se consulta en una nueva para devolver lo guardado.
            return transaccion.execute(estado -> repositorio.buscarPorIdentificacion(nuevo.getIdentificacion())
                    .map(existente -> {
                        LOG.warn("Solicitud de creación repetida: el cliente ya fue creado con esta identificación, "
                                + "no se crea otro: clienteId={}", existente.getClienteId());
                        return new ResultadoCreacion(existente, false);
                    })
                    .orElseThrow(() -> e));
        }
    }

    @Override
    public CompletableFuture<Cliente> actualizar(Long id, Cliente datos) {
        return CompletableFuture.supplyAsync(() -> {
            var actualizado = transaccion.execute(estado -> {
                repositorio.buscarPorId(id).orElseThrow(() -> new ClienteNoEncontradoException(id));
                return repositorio.actualizar(new Cliente(id, datos.getNombre(), datos.getGenero(),
                        datos.getFechaNacimiento(), datos.getIdentificacion(), datos.getDireccion(),
                        datos.getTelefono(), datos.getContrasena(), datos.getEstado()));
            });
            LOG.info("Cliente actualizado: clienteId={}", actualizado.getClienteId());
            publicar(TipoEventoCliente.ACTUALIZADO, actualizado);
            return actualizado;
        }, ejecutor);
    }

    @Override
    public CompletableFuture<Void> eliminar(Long id) {
        return CompletableFuture.runAsync(() -> {
            var eliminado = transaccion.execute(estado -> {
                var existente = repositorio.buscarPorId(id).orElseThrow(() -> new ClienteNoEncontradoException(id));
                repositorio.eliminar(id);
                return existente;
            });
            LOG.info("Cliente eliminado: clienteId={}", eliminado.getClienteId());
            publicar(TipoEventoCliente.ELIMINADO, eliminado);
        }, ejecutor);
    }

    /** Se invoca después de confirmar la transacción; un fallo del broker no revierte ni falla la operación. */
    private void publicar(TipoEventoCliente tipo, Cliente cliente) {
        try {
            publicador.publicar(EventoCliente.de(tipo, cliente, LocalDateTime.now(reloj)));
        } catch (RuntimeException e) {
            LOG.warn("No se pudo publicar el evento, la operación ya estaba confirmada: tipo={}, clienteId={}",
                    tipo, cliente.getClienteId(), e);
        }
    }
}
