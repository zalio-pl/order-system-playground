package dev.playground.orders.order;

public class IllegalStatusTransitionException extends RuntimeException {

	public IllegalStatusTransitionException(OrderId orderId, OrderStatus from, String transition) {
		super("Order %s cannot %s from %s".formatted(orderId.value(), transition, from.getClass().getSimpleName()));
	}
}
