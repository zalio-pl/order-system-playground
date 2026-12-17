package dev.playground.orders.order.web;

import dev.playground.orders.order.OrderId;
import dev.playground.orders.order.OrderPlacement;
import dev.playground.orders.order.PlacementResult.Created;
import dev.playground.orders.order.PlacementResult.Replayed;
import dev.playground.orders.order.web.api.OrdersApi;
import dev.playground.orders.order.web.api.model.OrderDto;
import dev.playground.orders.order.web.api.model.PlaceOrderRequestDto;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
class OrdersController implements OrdersApi {

	private final OrderPlacement placement;

	OrdersController(OrderPlacement placement) {
		this.placement = placement;
	}

	@Override
	public ResponseEntity<OrderDto> placeOrder(UUID idempotencyKey, PlaceOrderRequestDto request) {
		return switch (placement.place(idempotencyKey, OrderApiMapper.toCommand(request))) {
			case Created(var order) -> ResponseEntity
					.created(ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(order.id().value()).toUri())
					.body(OrderApiMapper.toDto(order));
			case Replayed(var order) -> ResponseEntity.ok(OrderApiMapper.toDto(order));
		};
	}

	@Override
	public ResponseEntity<OrderDto> getOrder(UUID orderId) {
		return placement.find(new OrderId(orderId))
				.map(order -> ResponseEntity.ok(OrderApiMapper.toDto(order)))
				.orElseThrow(() -> new OrderNotFoundException(orderId));
	}
}
