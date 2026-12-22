package com.banking.accountservice.infraestructura.persistencia;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovimientoJpaRepositorio extends JpaRepository<MovimientoJpaEntity, Long> {

    boolean existsByClaveIdempotencia(UUID claveIdempotencia);
}
