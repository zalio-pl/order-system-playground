package dev.playground.orders.order;

public record Address(String fullName, String street, String postalCode, String city, String country) {

	public Address {
		requireText(fullName, "fullName");
		requireText(street, "street");
		requireText(postalCode, "postalCode");
		requireText(city, "city");
		requireText(country, "country");
	}

	private static void requireText(String value, String field) {
		if (value == null || value.isBlank()) {
			throw new OrderRuleViolationException("WAL-4", "delivery address needs " + field);
		}
	}
}
