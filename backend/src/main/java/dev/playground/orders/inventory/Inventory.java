package dev.playground.orders.inventory;

import dev.playground.orders.inventory.ReservationResult.Reserved;
import dev.playground.orders.inventory.ReservationResult.Shortage;
import dev.playground.orders.inventory.ReservationResult.Shortfall;
import dev.playground.orders.shared.Money;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Inventory {

	private final ProductRepository products;

	Inventory(ProductRepository products) {
		this.products = products;
	}

	/** Products that do not exist are missing from the result. */
	@Transactional(readOnly = true)
	public Map<ProductId, ProductQuote> quote(Collection<ProductId> productIds) {
		return products.findAllById(productIds.stream().map(ProductId::value).toList()).stream()
				.map(p -> new ProductQuote(new ProductId(p.id()), p.name(), new Money(p.price())))
				.collect(Collectors.toMap(ProductQuote::productId, Function.identity()));
	}

	/**
	 * Reserves every line or none (MAG-1). A concurrent reservation of the same product fails the
	 * caller's transaction on commit with an optimistic locking error (MAG-5).
	 */
	@Transactional
	public ReservationResult reserve(Map<ProductId, Integer> quantities) {
		var byId = products.findAllById(quantities.keySet().stream().map(ProductId::value).toList()).stream()
				.collect(Collectors.toMap(ProductEntity::id, Function.identity()));
		var shortfalls = new ArrayList<Shortfall>();
		quantities.forEach((productId, quantity) -> {
			var product = byId.get(productId.value());
			if (product == null) {
				throw new IllegalArgumentException("Unknown product " + productId.value());
			}
			if (product.available() < quantity) {
				shortfalls.add(new Shortfall(productId, quantity, product.available()));
			}
		});
		if (!shortfalls.isEmpty()) {
			return new Shortage(shortfalls);
		}
		quantities.forEach((productId, quantity) -> byId.get(productId.value()).reserve(quantity));
		return new Reserved();
	}
}
