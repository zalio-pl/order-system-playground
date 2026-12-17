package dev.playground.orders.order;

import dev.playground.orders.inventory.ProductId;
import java.util.List;

public class UnknownProductException extends RuntimeException {

	private final List<ProductId> productIds;

	UnknownProductException(List<ProductId> productIds) {
		super("Unknown products: " + productIds.stream().map(id -> id.value().toString()).toList());
		this.productIds = List.copyOf(productIds);
	}

	public List<ProductId> productIds() {
		return productIds;
	}
}
