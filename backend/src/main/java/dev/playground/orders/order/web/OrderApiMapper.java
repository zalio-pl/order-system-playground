package dev.playground.orders.order.web;

import dev.playground.orders.inventory.ProductId;
import dev.playground.orders.order.Address;
import dev.playground.orders.order.LineIssue;
import dev.playground.orders.order.LineIssue.OutOfStock;
import dev.playground.orders.order.LineIssue.PriceChanged;
import dev.playground.orders.order.Order;
import dev.playground.orders.order.OrderRuleViolationException;
import dev.playground.orders.order.OrderStatus.AwaitingPayment;
import dev.playground.orders.order.OrderStatus.Placed;
import dev.playground.orders.order.OrderStatus.Rejected;
import dev.playground.orders.order.PlaceOrderCommand;
import dev.playground.orders.order.PlaceOrderCommand.RequestedLine;
import dev.playground.orders.order.web.api.model.AddressDto;
import dev.playground.orders.order.web.api.model.LineIssueDto;
import dev.playground.orders.order.web.api.model.MoneyDto;
import dev.playground.orders.order.web.api.model.OrderDto;
import dev.playground.orders.order.web.api.model.OrderLineDto;
import dev.playground.orders.order.web.api.model.OrderStatusDto;
import dev.playground.orders.order.web.api.model.PlaceOrderRequestDto;
import dev.playground.orders.shared.Money;
import java.time.ZoneOffset;
import java.util.List;

final class OrderApiMapper {

	private OrderApiMapper() {
	}

	static PlaceOrderCommand toCommand(PlaceOrderRequestDto request) {
		// @Valid on the generated List<@Valid ...> skips null elements.
		if (request.lines().contains(null)) {
			throw new OrderRuleViolationException("WAL-1", "order line cannot be null");
		}
		var lines = request.lines().stream()
				.map(l -> new RequestedLine(new ProductId(l.productId()), l.quantity(), Money.of(l.expectedUnitPrice().amount())))
				.toList();
		var a = request.deliveryAddress();
		return new PlaceOrderCommand(lines, new Address(a.fullName(), a.street(), a.postalCode(), a.city(), a.country()));
	}

	static OrderDto toDto(Order order) {
		var lines = order.lines().stream()
				.map(l -> new OrderLineDto(l.productId().value(), l.productName(), l.quantity(), money(l.unitPrice()), money(l.lineTotal())))
				.toList();
		var a = order.deliveryAddress();
		var rejectedLines = order.status() instanceof Rejected(var missing)
				? missing.stream().map(OrderApiMapper::lineIssue).toList()
				: List.<LineIssueDto>of();
		return new OrderDto(order.id().value(), status(order), lines, money(order.total()),
				new AddressDto(a.fullName(), a.street(), a.postalCode(), a.city(), a.country()),
				order.placedAt().atOffset(ZoneOffset.UTC), rejectedLines);
	}

	static LineIssueDto lineIssue(LineIssue issue) {
		return switch (issue) {
			case PriceChanged(var productId, var expected, var current) -> new LineIssueDto(productId.value(),
					LineIssueDto.ReasonEnum.PRICE_CHANGED, money(expected), money(current), null, null);
			case OutOfStock(var productId, var requested, var available) -> new LineIssueDto(productId.value(),
					LineIssueDto.ReasonEnum.OUT_OF_STOCK, null, null, requested, available);
		};
	}

	private static OrderStatusDto status(Order order) {
		return switch (order.status()) {
			case Placed _ -> OrderStatusDto.PLACED;
			case AwaitingPayment _ -> OrderStatusDto.AWAITING_PAYMENT;
			case Rejected _ -> OrderStatusDto.REJECTED;
		};
	}

	private static MoneyDto money(Money money) {
		return new MoneyDto(money.amount().toPlainString(), MoneyDto.CurrencyEnum.PLN);
	}
}
