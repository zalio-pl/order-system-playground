package dev.playground.orders.inventory;

import java.util.List;

public sealed interface ReservationResult {

	record Reserved() implements ReservationResult {
	}

	record Shortage(List<Shortfall> shortfalls) implements ReservationResult {

		public Shortage {
			shortfalls = List.copyOf(shortfalls);
		}
	}

	record Shortfall(ProductId productId, int requested, int available) {
	}
}
