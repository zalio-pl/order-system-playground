package dev.playground.orders.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.playground.orders.inventory.ProductId;
import dev.playground.orders.order.LineIssue.OutOfStock;
import dev.playground.orders.order.OrderStatus.AwaitingPayment;
import dev.playground.orders.order.OrderStatus.Placed;
import dev.playground.orders.order.OrderStatus.Rejected;
import dev.playground.orders.shared.Money;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class OrderTest {

	private static final Address ADDRESS = new Address("Jan Kowalski", "Prosta 1", "00-001", "Warszawa", "Polska");
	private static final Instant NOW = Instant.parse("2026-12-17T12:00:00Z");

	@Test
	void placedOrderTotalsItsLines() {
		var order = place(line("249.00", 2), line("99.90", 1));

		assertThat(order.status()).isInstanceOf(Placed.class);
		assertThat(order.total()).isEqualTo(Money.of("597.90"));
	}

	@Test
	void confirmMovesPlacedToAwaitingPayment() {
		assertThat(place(line("10.00", 1)).confirm().status()).isInstanceOf(AwaitingPayment.class);
	}

	@Test
	void rejectKeepsMissingLines() {
		var line = line("10.00", 3);
		var missing = new OutOfStock(line.productId(), 3, 1);

		var rejected = place(line).reject(List.of(missing));

		assertThat(rejected.status()).isEqualTo(new Rejected(List.of(missing)));
	}

	@Test
	void confirmedOrderCannotBeRejected() {
		var line = line("10.00", 1);
		var confirmed = place(line).confirm();

		assertThatThrownBy(() -> confirmed.reject(List.of(new OutOfStock(line.productId(), 1, 0))))
				.isInstanceOf(IllegalStatusTransitionException.class);
	}

	@Test
	void rejectedOrderCannotBeConfirmed() {
		var line = line("10.00", 1);
		var rejected = place(line).reject(List.of(new OutOfStock(line.productId(), 1, 0)));

		assertThatThrownBy(rejected::confirm).isInstanceOf(IllegalStatusTransitionException.class);
	}

	@Test
	void requiresAtLeastOneLine() {
		assertThatThrownBy(OrderTest::place).isInstanceOf(OrderRuleViolationException.class)
				.extracting("rule").isEqualTo("WAL-1");
	}

	@Test
	void allowsAtMostTwentyLines() {
		var lines = IntStream.range(0, 21).mapToObj(_ -> line("1.00", 1)).toArray(OrderLine[]::new);

		assertThatThrownBy(() -> place(lines)).extracting("rule").isEqualTo("WAL-1");
	}

	@Test
	void productCannotRepeat() {
		var product = new ProductId(UUID.randomUUID());

		assertThatThrownBy(() -> place(
				new OrderLine(product, "Keyboard", 1, Money.of("10.00")),
				new OrderLine(product, "Keyboard", 2, Money.of("10.00"))))
				.extracting("rule").isEqualTo("WAL-3");
	}

	@Test
	void quantityMustBeBetweenOneAndNinetyNine() {
		assertThatThrownBy(() -> line("1.00", 0)).extracting("rule").isEqualTo("WAL-2");
		assertThatThrownBy(() -> line("1.00", 100)).extracting("rule").isEqualTo("WAL-2");
	}

	@Test
	void deliveryAddressFieldsAreRequired() {
		assertThatThrownBy(() -> new Address("Jan Kowalski", " ", "00-001", "Warszawa", "Polska"))
				.extracting("rule").isEqualTo("WAL-4");
	}

	private static Order place(OrderLine... lines) {
		return Order.place(OrderId.random(), List.of(lines), ADDRESS, NOW);
	}

	private static OrderLine line(String unitPrice, int quantity) {
		return new OrderLine(new ProductId(UUID.randomUUID()), "Product", quantity, Money.of(unitPrice));
	}
}
