package dev.playground.orders.shared;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class MoneyTest {

	@Test
	void amountsDifferingOnlyInScaleAreEqual() {
		assertThat(new Money(new BigDecimal("249.0"))).isEqualTo(Money.of("249.00"));
		assertThat(Money.of("249")).hasSameHashCodeAs(Money.of("249.00"));
	}

	@Test
	void rejectsMoreThanTwoDecimalPlaces() {
		assertThatIllegalArgumentException().isThrownBy(() -> Money.of("1.005"));
	}

	@Test
	void acceptsTrailingZerosBeyondTwoPlaces() {
		assertThat(Money.of("1.500")).isEqualTo(Money.of("1.50"));
	}

	@Test
	void rejectsNegativeAmount() {
		assertThatIllegalArgumentException().isThrownBy(() -> Money.of("-0.01"));
	}

	@Test
	void multipliesAndAddsExactly() {
		assertThat(Money.of("0.10").times(3).plus(Money.of("0.20"))).isEqualTo(Money.of("0.50"));
	}

	@Test
	void comparesByAmount() {
		assertThat(Money.of("10.00")).isGreaterThan(Money.of("9.99"));
	}
}
