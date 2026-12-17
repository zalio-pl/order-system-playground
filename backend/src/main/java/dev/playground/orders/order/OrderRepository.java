package dev.playground.orders.order;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface OrderRepository extends JpaRepository<OrderEntity, UUID> {

	Optional<OrderEntity> findByIdempotencyKey(UUID idempotencyKey);
}
