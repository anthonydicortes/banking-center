package com.banking.customerservice.infraestructura.persistencia;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ClienteJpaRepositorio extends JpaRepository<ClienteJpaEntity, Long> {
}
