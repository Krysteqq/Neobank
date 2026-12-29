package io.github.krysteq.neobank.fx.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ExchangeRepository extends JpaRepository<Exchange, UUID> {

    Optional<Exchange> findByUserIdAndIdempotencyKey(UUID userId, String idempotencyKey);
}
