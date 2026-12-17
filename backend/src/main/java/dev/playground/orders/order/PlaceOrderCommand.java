package dev.playground.orders.order;

import dev.playground.orders.inventory.ProductId;
import dev.playground.orders.shared.Money;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.stream.Collectors;

public record PlaceOrderCommand(List<RequestedLine> lines, Address deliveryAddress) {

	public PlaceOrderCommand {
		lines = List.copyOf(lines);
	}

	public record RequestedLine(ProductId productId, int quantity, Money expectedUnitPrice) {
	}

	String fingerprint() {
		var canonical = lines.stream()
				.map(l -> l.productId().value() + ":" + l.quantity() + ":" + l.expectedUnitPrice().amount().toPlainString())
				.collect(Collectors.joining(";"))
				+ "|" + String.join("\u001f", deliveryAddress.fullName(), deliveryAddress.street(),
						deliveryAddress.postalCode(), deliveryAddress.city(), deliveryAddress.country());
		try {
			var digest = MessageDigest.getInstance("SHA-256").digest(canonical.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		}
		catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}
}
