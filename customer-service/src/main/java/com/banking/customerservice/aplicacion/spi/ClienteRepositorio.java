package com.banking.customerservice.aplicacion.spi;

import com.banking.customerservice.dominio.entidades.Cliente;
import java.util.List;
import java.util.Optional;

public interface ClienteRepositorio {

    List<Cliente> listar();

    Optional<Cliente> buscarPorId(Long id);
}
