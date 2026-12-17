package dev.playground.orders.order;

import dev.playground.orders.order.LineIssue.OutOfStock;
import java.util.List;

public sealed interface OrderStatus {

	record Placed() implements OrderStatus {
	}

	record AwaitingPayment() implements OrderStatus {
	}

	record Rejected(List<OutOfStock> missingLines) implements OrderStatus {

		public Rejected {
			if (missingLines.isEmpty()) {
				throw new IllegalArgumentException("Rejected order needs at least one missing line");
			}
			missingLines = List.copyOf(missingLines);
		}
	}
}
