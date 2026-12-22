package com.banking.accountservice.infraestructura.persistencia;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CuentaJpaRepositorio extends JpaRepository<CuentaJpaEntity, Long> {

    Optional<CuentaJpaEntity> findByNumeroCuenta(String numeroCuenta);

    List<CuentaJpaEntity> findByClienteIdOrderByIdAsc(Long clienteId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CuentaJpaEntity> findConBloqueoByNumeroCuenta(String numeroCuenta);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CuentaJpaEntity> findConBloqueoById(Long id);
}
