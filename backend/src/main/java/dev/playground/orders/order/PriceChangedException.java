package dev.playground.orders.order;

import dev.playground.orders.order.LineIssue.PriceChanged;
import java.util.List;

public class PriceChangedException extends RuntimeException {

	private final List<PriceChanged> changes;

	public PriceChangedException(List<PriceChanged> changes) {
		super("Prices changed for %d line(s)".formatted(changes.size()));
		this.changes = List.copyOf(changes);
	}

	public List<PriceChanged> changes() {
		return changes;
	}
}
