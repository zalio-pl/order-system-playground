package dev.playground.orders.order;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "orders")
class OrderEntity {

	@Id
	UUID id;

	String status;

	@Column(name = "full_name")
	String fullName;

	String street;

	@Column(name = "postal_code")
	String postalCode;

	String city;

	String country;

	@Column(name = "placed_at")
	Instant placedAt;

	@Column(name = "idempotency_key")
	UUID idempotencyKey;

	@Column(name = "request_hash")
	String requestHash;

	@Version
	Long version;

	@ElementCollection
	@CollectionTable(name = "order_lines", joinColumns = @JoinColumn(name = "order_id"))
	@OrderColumn(name = "line_no")
	List<Line> lines = new ArrayList<>();

	@ElementCollection
	@CollectionTable(name = "order_rejected_lines", joinColumns = @JoinColumn(name = "order_id"))
	@OrderColumn(name = "line_no")
	List<RejectedLine> rejectedLines = new ArrayList<>();

	@Embeddable
	record Line(
			@Column(name = "product_id") UUID productId,
			@Column(name = "product_name") String productName,
			int quantity,
			@Column(name = "unit_price") BigDecimal unitPrice) {
	}

	@Embeddable
	record RejectedLine(
			@Column(name = "product_id") UUID productId,
			@Column(name = "requested_quantity") int requestedQuantity,
			@Column(name = "available_quantity") int availableQuantity) {
	}
}
