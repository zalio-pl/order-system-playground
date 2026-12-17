package dev.playground.orders.order;

public class OrderRuleViolationException extends RuntimeException {

	private final String rule;

	public OrderRuleViolationException(String rule, String message) {
		super(rule + ": " + message);
		this.rule = rule;
	}

	public String rule() {
		return rule;
	}
}
