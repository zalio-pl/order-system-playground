package dev.playground.orders.order.web;

import java.util.UUID;

class OrderNotFoundException extends RuntimeException {

	OrderNotFoundException(UUID orderId) {
		super("Order %s does not exist".formatted(orderId));
	}
}
