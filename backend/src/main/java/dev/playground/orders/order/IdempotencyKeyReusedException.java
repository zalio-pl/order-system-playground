package dev.playground.orders.order;

import java.util.UUID;

public class IdempotencyKeyReusedException extends RuntimeException {

	public IdempotencyKeyReusedException(UUID key) {
		super("Idempotency-Key %s was already used with a different request".formatted(key));
	}
}
