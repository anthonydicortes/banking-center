package com.banking.accountservice.infraestructura.persistencia;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovimientoJpaRepositorio extends JpaRepository<MovimientoJpaEntity, Long> {

    boolean existsByClaveIdempotencia(UUID claveIdempotencia);

    boolean existsByReversaDe(Long reversaDe);

    Optional<MovimientoJpaEntity> findByClaveIdempotencia(UUID claveIdempotencia);

    Optional<MovimientoJpaEntity> findFirstByCuentaIdOrderByIdDesc(Long cuentaId);

    List<MovimientoJpaEntity> findAllByOrderByFechaDescIdDesc();
}
