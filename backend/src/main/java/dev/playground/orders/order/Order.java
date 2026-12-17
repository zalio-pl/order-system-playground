package dev.playground.orders.order;

import dev.playground.orders.order.LineIssue.OutOfStock;
import dev.playground.orders.order.OrderStatus.AwaitingPayment;
import dev.playground.orders.order.OrderStatus.Placed;
import dev.playground.orders.order.OrderStatus.Rejected;
import dev.playground.orders.shared.Money;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

public record Order(OrderId id, List<OrderLine> lines, Address deliveryAddress, OrderStatus status, Instant placedAt) {

	static final int MAX_LINES = 20;

	public Order {
		Objects.requireNonNull(id, "id");
		Objects.requireNonNull(deliveryAddress, "deliveryAddress");
		Objects.requireNonNull(status, "status");
		Objects.requireNonNull(placedAt, "placedAt");
		lines = List.copyOf(lines);
		if (lines.isEmpty() || lines.size() > MAX_LINES) {
			throw new OrderRuleViolationException("WAL-1",
					"order must have 1-%d lines, had %d".formatted(MAX_LINES, lines.size()));
		}
		var products = new HashSet<>();
		for (var line : lines) {
			if (!products.add(line.productId())) {
				throw new OrderRuleViolationException("WAL-3",
						"product %s appears more than once".formatted(line.productId().value()));
			}
		}
	}

	public static Order place(OrderId id, List<OrderLine> lines, Address deliveryAddress, Instant placedAt) {
		return new Order(id, lines, deliveryAddress, new Placed(), placedAt);
	}

	public Order confirm() {
		return withStatus(switch (status) {
			case Placed _ -> new AwaitingPayment();
			case AwaitingPayment _, Rejected _ -> throw new IllegalStatusTransitionException(id, status, "confirm");
		});
	}

	public Order reject(List<OutOfStock> missingLines) {
		return withStatus(switch (status) {
			case Placed _ -> new Rejected(missingLines);
			case AwaitingPayment _, Rejected _ -> throw new IllegalStatusTransitionException(id, status, "reject");
		});
	}

	public Money total() {
		return lines.stream().map(OrderLine::lineTotal).reduce(Money.ZERO, Money::plus);
	}

	private Order withStatus(OrderStatus next) {
		return new Order(id, lines, deliveryAddress, next, placedAt);
	}
}
