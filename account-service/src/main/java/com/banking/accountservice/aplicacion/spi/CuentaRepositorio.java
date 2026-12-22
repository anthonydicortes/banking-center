package com.banking.accountservice.aplicacion.spi;

import com.banking.accountservice.dominio.entidades.Cuenta;
import java.util.List;
import java.util.Optional;

public interface CuentaRepositorio {

    List<Cuenta> listar();

    Optional<Cuenta> buscarPorId(Long id);

    Optional<Cuenta> buscarPorNumeroCuenta(String numeroCuenta);

    /** Cuentas del cliente, ordenadas por id. */
    List<Cuenta> listarPorClienteId(Long clienteId);

    /** Como buscarPorNumeroCuenta, pero con bloqueo de escritura hasta el fin de la transacción. */
    Optional<Cuenta> buscarPorNumeroCuentaParaActualizar(String numeroCuenta);

    /** Como buscarPorId, pero con bloqueo de escritura hasta el fin de la transacción. */
    Optional<Cuenta> buscarPorIdParaActualizar(Long id);

    /** Inserta una cuenta nueva. Lanza CuentaDuplicadaException si el número de cuenta ya existe. */
    Cuenta crear(Cuenta nueva);

    /** Reemplaza los datos de la cuenta existente {@code cuenta.id()}. Lanza CuentaNoEncontradaException o CuentaDuplicadaException. */
    Cuenta actualizar(Cuenta cuenta);

    void eliminar(Long id);
}
