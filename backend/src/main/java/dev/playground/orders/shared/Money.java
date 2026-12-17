package dev.playground.orders.shared;

import java.math.BigDecimal;
import java.util.Objects;

/** Amount in PLN, the only currency (PAY-1). */
public record Money(BigDecimal amount) implements Comparable<Money> {

	public static final Money ZERO = new Money(BigDecimal.ZERO);

	public Money {
		Objects.requireNonNull(amount, "amount");
		if (amount.signum() < 0) {
			throw new IllegalArgumentException("Money cannot be negative: " + amount);
		}
		if (amount.stripTrailingZeros().scale() > 2) {
			throw new IllegalArgumentException("Money has at most 2 decimal places: " + amount);
		}
		// Fixed scale keeps record equals consistent with compareTo: 249.0 and 249.00 are the same amount.
		amount = amount.setScale(2);
	}

	public static Money of(String amount) {
		return new Money(new BigDecimal(amount));
	}

	public Money plus(Money other) {
		return new Money(amount.add(other.amount));
	}

	public Money times(int quantity) {
		return new Money(amount.multiply(BigDecimal.valueOf(quantity)));
	}

	@Override
	public int compareTo(Money other) {
		return amount.compareTo(other.amount);
	}

	@Override
	public String toString() {
		return amount.toPlainString() + " PLN";
	}
}
