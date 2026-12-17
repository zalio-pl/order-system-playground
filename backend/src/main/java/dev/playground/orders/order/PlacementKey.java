package dev.playground.orders.order;

import java.util.UUID;

record PlacementKey(UUID idempotencyKey, String requestHash) {
}
