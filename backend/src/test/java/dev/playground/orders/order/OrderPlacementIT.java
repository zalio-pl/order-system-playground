package dev.playground.orders.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.playground.orders.TestcontainersConfiguration;
import dev.playground.orders.inventory.ProductId;
import dev.playground.orders.order.LineIssue.OutOfStock;
import dev.playground.orders.order.LineIssue.PriceChanged;
import dev.playground.orders.order.OrderStatus.AwaitingPayment;
import dev.playground.orders.order.OrderStatus.Rejected;
import dev.playground.orders.order.PlaceOrderCommand.RequestedLine;
import dev.playground.orders.order.PlacementResult.Created;
import dev.playground.orders.order.PlacementResult.Replayed;
import dev.playground.orders.shared.Money;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class OrderPlacementIT {

	private static final Address ADDRESS = new Address("Jan Kowalski", "Prosta 1", "00-001", "Warszawa", "Polska");

	@Autowired
	OrderPlacement placement;

	@Autowired
	JdbcClient jdbc;

	@Test
	void reservesStockAndAwaitsPayment() {
		var keyboard = product("249.00", 5);

		var result = placement.place(UUID.randomUUID(), command(line(keyboard, 2, "249.00")));

		assertThat(result).isInstanceOf(Created.class);
		assertThat(result.order().status()).isInstanceOf(AwaitingPayment.class);
		assertThat(result.order().total()).isEqualTo(Money.of("498.00"));
		assertThat(reserved(keyboard)).isEqualTo(2);
		assertThat(placement.find(result.order().id())).contains(result.order());
	}

	@Test
	void rejectsWholeOrderWhenAnyLineIsShortAndReservesNothing() {
		var keyboard = product("249.00", 5);
		var monitor = product("1199.00", 1);

		var result = placement.place(UUID.randomUUID(),
				command(line(keyboard, 1, "249.00"), line(monitor, 3, "1199.00")));

		assertThat(result.order().status()).isEqualTo(new Rejected(List.of(new OutOfStock(monitor, 3, 1))));
		assertThat(reserved(keyboard)).isZero();
		assertThat(reserved(monitor)).isZero();
		assertThat(placement.find(result.order().id())).contains(result.order());
	}

	@Test
	void changedPriceCreatesNoOrder() {
		var keyboard = product("259.00", 5);
		var key = UUID.randomUUID();

		assertThatThrownBy(() -> placement.place(key, command(line(keyboard, 1, "249.00"))))
				.isInstanceOfSatisfying(PriceChangedException.class, e -> assertThat(e.changes())
						.containsExactly(new PriceChanged(keyboard, Money.of("249.00"), Money.of("259.00"))));
		assertThat(reserved(keyboard)).isZero();
		assertThat(jdbc.sql("SELECT count(*) FROM orders WHERE idempotency_key = ?").param(key).query(Long.class).single())
				.isZero();
	}

	@Test
	void unknownProductIsRefused() {
		var missing = new ProductId(UUID.randomUUID());

		assertThatThrownBy(() -> placement.place(UUID.randomUUID(), command(line(missing, 1, "1.00"))))
				.isInstanceOf(UnknownProductException.class);
	}

	@Test
	void sameKeyAndBodyReturnsTheFirstOrder() {
		var keyboard = product("249.00", 5);
		var key = UUID.randomUUID();
		var command = command(line(keyboard, 1, "249.00"));

		var first = placement.place(key, command);
		var second = placement.place(key, command);

		assertThat(second).isEqualTo(new Replayed(first.order()));
		assertThat(reserved(keyboard)).isEqualTo(1);
	}

	@Test
	void sameKeyWithDifferentBodyIsRefused() {
		var keyboard = product("249.00", 5);
		var key = UUID.randomUUID();
		placement.place(key, command(line(keyboard, 1, "249.00")));

		assertThatThrownBy(() -> placement.place(key, command(line(keyboard, 2, "249.00"))))
				.isInstanceOf(IdempotencyKeyReusedException.class);
	}

	@Test
	void twoCustomersRacingForTheLastItemGetOneReservation() throws Exception {
		var monitor = product("1199.00", 1);
		var start = new CountDownLatch(1);

		try (var executor = Executors.newFixedThreadPool(2)) {
			List<Future<PlacementResult>> results = List.of(
					executor.submit(() -> {
						start.await();
						return placement.place(UUID.randomUUID(), command(line(monitor, 1, "1199.00")));
					}),
					executor.submit(() -> {
						start.await();
						return placement.place(UUID.randomUUID(), command(line(monitor, 1, "1199.00")));
					}));
			start.countDown();

			var statuses = results.stream().map(f -> {
				try {
					return f.get().order().status().getClass().getSimpleName();
				}
				catch (Exception e) {
					throw new IllegalStateException(e);
				}
			}).toList();

			assertThat(statuses).containsExactlyInAnyOrder("AwaitingPayment", "Rejected");
		}
		assertThat(reserved(monitor)).isEqualTo(1);
	}

	private ProductId product(String price, int stock) {
		var id = UUID.randomUUID();
		jdbc.sql("INSERT INTO products (id, name, price, physical_stock, reserved, version) VALUES (?, ?, ?, ?, 0, 0)")
				.params(id, "Product " + id, new BigDecimal(price), stock)
				.update();
		return new ProductId(id);
	}

	private int reserved(ProductId product) {
		return jdbc.sql("SELECT reserved FROM products WHERE id = ?").param(product.value()).query(Integer.class).single();
	}

	private static PlaceOrderCommand command(RequestedLine... lines) {
		return new PlaceOrderCommand(List.of(lines), ADDRESS);
	}

	private static RequestedLine line(ProductId product, int quantity, String expectedPrice) {
		return new RequestedLine(product, quantity, Money.of(expectedPrice));
	}
}
