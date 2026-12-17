package dev.playground.orders.inventory;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "products")
class ProductEntity {

	@Id
	private UUID id;

	private String name;

	private BigDecimal price;

	@Column(name = "physical_stock")
	private int physicalStock;

	private int reserved;

	@Version
	private long version;

	protected ProductEntity() {
	}

	UUID id() {
		return id;
	}

	String name() {
		return name;
	}

	BigDecimal price() {
		return price;
	}

	int available() {
		return physicalStock - reserved;
	}

	void reserve(int quantity) {
		if (quantity > available()) {
			throw new IllegalStateException("Cannot reserve %d of product %s, %d available".formatted(quantity, id, available()));
		}
		reserved += quantity;
	}
}
