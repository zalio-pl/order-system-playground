package dev.playground.orders.order;

public sealed interface PlacementResult {

	Order order();

	record Created(Order order) implements PlacementResult {
	}

	record Replayed(Order order) implements PlacementResult {
	}
}
