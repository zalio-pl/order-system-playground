package dev.playground.orders.order;

import dev.playground.orders.inventory.Inventory;
import dev.playground.orders.inventory.ProductId;
import dev.playground.orders.inventory.ReservationResult.Reserved;
import dev.playground.orders.inventory.ReservationResult.Shortage;
import dev.playground.orders.order.LineIssue.OutOfStock;
import dev.playground.orders.order.LineIssue.PriceChanged;
import dev.playground.orders.order.PlaceOrderCommand.RequestedLine;
import dev.playground.orders.order.PlacementResult.Created;
import dev.playground.orders.order.PlacementResult.Replayed;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class OrderPlacement {

	private final OrderRepository orders;
	private final Inventory inventory;
	private final TransactionTemplate transaction;
	private final TransactionTemplate readOnlyTransaction;
	private final Clock clock;

	OrderPlacement(OrderRepository orders, Inventory inventory, PlatformTransactionManager transactionManager, Clock clock) {
		this.orders = orders;
		this.inventory = inventory;
		this.transaction = new TransactionTemplate(transactionManager);
		this.readOnlyTransaction = new TransactionTemplate(transactionManager);
		this.readOnlyTransaction.setReadOnly(true);
		this.clock = clock;
	}

	/**
	 * Each attempt runs in a fresh transaction, so a retry re-reads stock after losing a race for it (MAG-5)
	 * and finds the winner's order after a concurrent request with the same key.
	 */
	@Retryable(includes = {ObjectOptimisticLockingFailureException.class, DataIntegrityViolationException.class},
			maxRetries = 3, delay = 20, jitter = 10)
	public PlacementResult place(UUID idempotencyKey, PlaceOrderCommand command) {
		return transaction.execute(_ -> placeInTransaction(new PlacementKey(idempotencyKey, command.fingerprint()), command));
	}

	public Optional<Order> find(OrderId id) {
		return readOnlyTransaction.execute(_ -> orders.findById(id.value()).map(OrderEntityMapper::toDomain));
	}

	private PlacementResult placeInTransaction(PlacementKey key, PlaceOrderCommand command) {
		var existing = orders.findByIdempotencyKey(key.idempotencyKey());
		if (existing.isPresent()) {
			if (!existing.get().requestHash.equals(key.requestHash())) {
				throw new IdempotencyKeyReusedException(key.idempotencyKey());
			}
			return new Replayed(OrderEntityMapper.toDomain(existing.get()));
		}

		var productIds = command.lines().stream().map(RequestedLine::productId).toList();
		var quotes = inventory.quote(productIds);
		var unknown = productIds.stream().filter(id -> !quotes.containsKey(id)).toList();
		if (!unknown.isEmpty()) {
			throw new UnknownProductException(unknown);
		}

		var lines = command.lines().stream()
				.map(l -> {
					var quote = quotes.get(l.productId());
					return new OrderLine(l.productId(), quote.name(), l.quantity(), quote.price());
				})
				.toList();
		var placed = Order.place(OrderId.random(), lines, command.deliveryAddress(),
				clock.instant().truncatedTo(ChronoUnit.MICROS));

		var priceChanges = command.lines().stream()
				.filter(l -> l.expectedUnitPrice().compareTo(quotes.get(l.productId()).price()) != 0)
				.map(l -> new PriceChanged(l.productId(), l.expectedUnitPrice(), quotes.get(l.productId()).price()))
				.toList();
		if (!priceChanges.isEmpty()) {
			throw new PriceChangedException(priceChanges);
		}

		var quantities = new LinkedHashMap<ProductId, Integer>();
		placed.lines().forEach(l -> quantities.put(l.productId(), l.quantity()));
		var order = switch (inventory.reserve(quantities)) {
			case Reserved _ -> placed.confirm();
			case Shortage(var shortfalls) -> placed.reject(shortfalls.stream()
					.map(s -> new OutOfStock(s.productId(), s.requested(), s.available()))
					.toList());
		};

		orders.saveAndFlush(OrderEntityMapper.toEntity(order, key));
		return new Created(order);
	}
}
