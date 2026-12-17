package dev.playground.orders.order;

import dev.playground.orders.inventory.ProductId;
import dev.playground.orders.shared.Money;
import java.util.Objects;

public record OrderLine(ProductId productId, String productName, int quantity, Money unitPrice) {

	static final int MIN_QUANTITY = 1;
	static final int MAX_QUANTITY = 99;

	public OrderLine {
		Objects.requireNonNull(productId, "productId");
		Objects.requireNonNull(productName, "productName");
		Objects.requireNonNull(unitPrice, "unitPrice");
		if (quantity < MIN_QUANTITY || quantity > MAX_QUANTITY) {
			throw new OrderRuleViolationException("WAL-2",
					"quantity must be %d-%d, was %d".formatted(MIN_QUANTITY, MAX_QUANTITY, quantity));
		}
	}

	public Money lineTotal() {
		return unitPrice.times(quantity);
	}
}
