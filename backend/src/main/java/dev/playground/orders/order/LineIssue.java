package dev.playground.orders.order;

import dev.playground.orders.inventory.ProductId;
import dev.playground.orders.shared.Money;

public sealed interface LineIssue {

	ProductId productId();

	record PriceChanged(ProductId productId, Money expectedUnitPrice, Money currentUnitPrice) implements LineIssue {
	}

	record OutOfStock(ProductId productId, int requestedQuantity, int availableQuantity) implements LineIssue {
	}
}
