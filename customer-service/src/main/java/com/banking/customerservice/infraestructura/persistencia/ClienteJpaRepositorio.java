package com.banking.customerservice.infraestructura.persistencia;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClienteJpaRepositorio extends JpaRepository<ClienteJpaEntity, Long> {

    Optional<ClienteJpaEntity> findByIdentificacion(String identificacion);
}
