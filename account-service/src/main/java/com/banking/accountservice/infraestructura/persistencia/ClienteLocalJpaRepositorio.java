package com.banking.accountservice.infraestructura.persistencia;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ClienteLocalJpaRepositorio extends JpaRepository<ClienteLocalJpaEntity, Long> {
}
