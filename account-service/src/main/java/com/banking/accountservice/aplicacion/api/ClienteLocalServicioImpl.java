package com.banking.accountservice.aplicacion.api;

import com.banking.accountservice.aplicacion.spi.ClienteLocalRepositorio;
import com.banking.accountservice.dominio.entidades.ClienteLocal;
import com.banking.accountservice.dominio.eventos.EventoCliente;
import com.banking.accountservice.dominio.eventos.TipoEventoCliente;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

@Service
public class ClienteLocalServicioImpl implements ClienteLocalServicio {

    private static final Logger LOG = LoggerFactory.getLogger(ClienteLocalServicioImpl.class);

    private final ClienteLocalRepositorio repositorio;
    private final TransactionOperations transaccion;
    private final Executor ejecutor;

    public ClienteLocalServicioImpl(ClienteLocalRepositorio repositorio, TransactionOperations transaccion,
                                    @Qualifier("ejecutorAplicacion") Executor ejecutor) {
        this.repositorio = repositorio;
        this.transaccion = transaccion;
        this.ejecutor = ejecutor;
    }

    @Override
    public CompletableFuture<Void> aplicar(EventoCliente evento) {
        return CompletableFuture.runAsync(() -> transaccion.executeWithoutResult(estado -> {
            var actual = repositorio.buscarPorId(evento.clienteId());
            if (actual.isPresent() && actual.get().superaA(evento.fecha())) {
                LOG.info("Evento ignorado por ser más viejo que la copia local: idEvento={}, tipo={}, clienteId={}",
                        evento.idEvento(), evento.tipo(), evento.clienteId());
                return;
            }
            if (evento.tipo() == TipoEventoCliente.ELIMINADO) {
                repositorio.eliminar(evento.clienteId());
                LOG.info("Evento de cliente aplicado, copia local eliminada: idEvento={}, clienteId={}",
                        evento.idEvento(), evento.clienteId());
            } else {
                repositorio.guardar(new ClienteLocal(evento.clienteId(), evento.nombre(), evento.estado(),
                        evento.fecha()));
                LOG.info("Evento de cliente aplicado: idEvento={}, tipo={}, clienteId={}", evento.idEvento(),
                        evento.tipo(), evento.clienteId());
            }
        }), ejecutor);
    }
}
