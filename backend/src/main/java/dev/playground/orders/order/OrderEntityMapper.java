package dev.playground.orders.order;

import dev.playground.orders.inventory.ProductId;
import dev.playground.orders.order.LineIssue.OutOfStock;
import dev.playground.orders.order.OrderStatus.AwaitingPayment;
import dev.playground.orders.order.OrderStatus.Placed;
import dev.playground.orders.order.OrderStatus.Rejected;
import dev.playground.orders.shared.Money;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

final class OrderEntityMapper {

	private OrderEntityMapper() {
	}

	static OrderEntity toEntity(Order order, PlacementKey key) {
		var entity = new OrderEntity();
		entity.id = order.id().value();
		entity.status = statusName(order.status());
		var address = order.deliveryAddress();
		entity.fullName = address.fullName();
		entity.street = address.street();
		entity.postalCode = address.postalCode();
		entity.city = address.city();
		entity.country = address.country();
		entity.placedAt = order.placedAt();
		entity.idempotencyKey = key.idempotencyKey();
		entity.requestHash = key.requestHash();
		entity.lines = order.lines().stream()
				.map(l -> new OrderEntity.Line(l.productId().value(), l.productName(), l.quantity(), l.unitPrice().amount()))
				.collect(Collectors.toCollection(ArrayList::new));
		if (order.status() instanceof Rejected(var missing)) {
			entity.rejectedLines = missing.stream()
					.map(m -> new OrderEntity.RejectedLine(m.productId().value(), m.requestedQuantity(), m.availableQuantity()))
					.collect(Collectors.toCollection(ArrayList::new));
		}
		return entity;
	}

	static Order toDomain(OrderEntity entity) {
		var lines = entity.lines.stream()
				.map(l -> new OrderLine(new ProductId(l.productId()), l.productName(), l.quantity(), new Money(l.unitPrice())))
				.toList();
		var address = new Address(entity.fullName, entity.street, entity.postalCode, entity.city, entity.country);
		return new Order(new OrderId(entity.id), lines, address, status(entity), entity.placedAt);
	}

	private static String statusName(OrderStatus status) {
		return switch (status) {
			case Placed _ -> "PLACED";
			case AwaitingPayment _ -> "AWAITING_PAYMENT";
			case Rejected _ -> "REJECTED";
		};
	}

	private static OrderStatus status(OrderEntity entity) {
		return switch (entity.status) {
			case "PLACED" -> new Placed();
			case "AWAITING_PAYMENT" -> new AwaitingPayment();
			case "REJECTED" -> new Rejected(rejectedLines(entity));
			default -> throw new IllegalStateException("Unknown order status " + entity.status);
		};
	}

	private static List<OutOfStock> rejectedLines(OrderEntity entity) {
		return entity.rejectedLines.stream()
				.map(r -> new OutOfStock(new ProductId(r.productId()), r.requestedQuantity(), r.availableQuantity()))
				.toList();
	}
}
