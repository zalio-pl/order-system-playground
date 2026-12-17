package dev.playground.orders.inventory;

import dev.playground.orders.shared.Money;

public record ProductQuote(ProductId productId, String name, Money price) {
}
