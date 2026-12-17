package dev.playground.orders.order.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import dev.playground.orders.inventory.ProductId;
import dev.playground.orders.order.Address;
import dev.playground.orders.order.IdempotencyKeyReusedException;
import dev.playground.orders.order.LineIssue.OutOfStock;
import dev.playground.orders.order.LineIssue.PriceChanged;
import dev.playground.orders.order.Order;
import dev.playground.orders.order.OrderId;
import dev.playground.orders.order.OrderLine;
import dev.playground.orders.order.OrderPlacement;
import dev.playground.orders.order.OrderRuleViolationException;
import dev.playground.orders.order.PlaceOrderCommand;
import dev.playground.orders.order.PlaceOrderCommand.RequestedLine;
import dev.playground.orders.order.PlacementResult.Created;
import dev.playground.orders.order.PlacementResult.Replayed;
import dev.playground.orders.order.PriceChangedException;
import dev.playground.orders.shared.Money;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@WebMvcTest(OrdersController.class)
class OrdersControllerTest {

	private static final UUID KEY = UUID.fromString("7b0e1f9c-1111-4c2a-9d3e-000000000001");
	private static final ProductId KEYBOARD = new ProductId(UUID.fromString("3f1c6a52-6a0e-4b8e-9a51-0b6f3c2f7a01"));
	private static final Address ADDRESS = new Address("Jan Kowalski", "Prosta 1", "00-001", "Warszawa", "Polska");
	private static final String VALID_BODY = """
			{
			  "lines": [{"productId": "3f1c6a52-6a0e-4b8e-9a51-0b6f3c2f7a01", "quantity": 2,
			             "expectedUnitPrice": {"amount": "249.00", "currency": "PLN"}}],
			  "deliveryAddress": {"fullName": "Jan Kowalski", "street": "Prosta 1", "postalCode": "00-001",
			                      "city": "Warszawa", "country": "Polska"}
			}
			""";

	@Autowired
	MockMvcTester mvc;

	@MockitoBean
	OrderPlacement placement;

	@Test
	void createdOrderReturns201WithLocation() {
		var order = order().confirm();
		given(placement.place(eq(KEY), any())).willReturn(new Created(order));

		var response = post(VALID_BODY);

		assertThat(response).hasStatus(HttpStatus.CREATED)
				.hasHeader("Location", "http://localhost/orders/" + order.id().value());
		assertThat(response).bodyJson().extractingPath("$.status").isEqualTo("AWAITING_PAYMENT");
		assertThat(response).bodyJson().extractingPath("$.total.amount").isEqualTo("498.00");
		assertThat(response).bodyJson().extractingPath("$.rejectedLines").asArray().isEmpty();
		then(placement).should().place(KEY, new PlaceOrderCommand(
				List.of(new RequestedLine(KEYBOARD, 2, Money.of("249.00"))), ADDRESS));
	}

	@Test
	void rejectedOrderListsMissingLines() {
		var order = order().reject(List.of(new OutOfStock(KEYBOARD, 2, 1)));
		given(placement.place(eq(KEY), any())).willReturn(new Created(order));

		var response = post(VALID_BODY);

		assertThat(response).hasStatus(HttpStatus.CREATED);
		assertThat(response).bodyJson().extractingPath("$.status").isEqualTo("REJECTED");
		assertThat(response).bodyJson().extractingPath("$.rejectedLines[0].reason").isEqualTo("OUT_OF_STOCK");
		assertThat(response).bodyJson().extractingPath("$.rejectedLines[0].availableQuantity").isEqualTo(1);
	}

	@Test
	void replayReturns200() {
		given(placement.place(eq(KEY), any())).willReturn(new Replayed(order().confirm()));

		assertThat(post(VALID_BODY)).hasStatus(HttpStatus.OK);
	}

	@Test
	void priceChangeReturns409WithIssues() {
		given(placement.place(eq(KEY), any())).willThrow(new PriceChangedException(
				List.of(new PriceChanged(KEYBOARD, Money.of("249.00"), Money.of("259.00")))));

		var response = post(VALID_BODY);

		assertThat(response).hasStatus(HttpStatus.CONFLICT).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
		assertThat(response).bodyJson().extractingPath("$.type").isEqualTo("/problems/price-changed");
		assertThat(response).bodyJson().extractingPath("$.issues[0].reason").isEqualTo("PRICE_CHANGED");
		assertThat(response).bodyJson().extractingPath("$.issues[0].currentUnitPrice.amount").isEqualTo("259.00");
	}

	@Test
	void reusedKeyReturns422() {
		given(placement.place(eq(KEY), any())).willThrow(new IdempotencyKeyReusedException(KEY));

		assertThat(post(VALID_BODY)).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)
				.bodyJson().extractingPath("$.type").isEqualTo("/problems/idempotency-key-reused");
	}

	@Test
	void missingIdempotencyKeyReturns400() {
		var response = mvc.post().uri("/orders").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY).exchange();

		assertThat(response).hasStatus(HttpStatus.BAD_REQUEST);
		then(placement).should(never()).place(any(), any());
	}

	@Test
	void invalidBodyReturns400WithFieldErrors() {
		var body = VALID_BODY.replace("\"quantity\": 2", "\"quantity\": 100").replace("\"Prosta 1\"", "\"\"");

		var response = post(body);

		assertThat(response).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(response).bodyJson().extractingPath("$.type").isEqualTo("/problems/validation-failed");
		assertThat(response).bodyJson().extractingPath("$.errors[*].field").asArray()
				.containsExactlyInAnyOrder("lines[0].quantity", "deliveryAddress.street");
		then(placement).should(never()).place(any(), any());
	}

	@Test
	void nullLineReturns400() {
		var body = VALID_BODY.replace("\"lines\": [", "\"lines\": [null, ");

		var response = post(body);

		assertThat(response).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(response).bodyJson().extractingPath("$.type").isEqualTo("/problems/validation-failed");
		then(placement).should(never()).place(any(), any());
	}

	@Test
	void ruleViolationReturns400() {
		given(placement.place(eq(KEY), any())).willThrow(new OrderRuleViolationException("WAL-3", "product repeats"));

		var response = post(VALID_BODY);

		assertThat(response).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(response).bodyJson().extractingPath("$.errors[0].field").isEqualTo("WAL-3");
	}

	@Test
	void unknownOrderReturns404() {
		var id = UUID.randomUUID();
		given(placement.find(new OrderId(id))).willReturn(Optional.empty());

		assertThat(mvc.get().uri("/orders/{id}", id).exchange()).hasStatus(HttpStatus.NOT_FOUND)
				.bodyJson().extractingPath("$.type").isEqualTo("/problems/order-not-found");
	}

	private MvcTestResult post(String body) {
		return mvc.post().uri("/orders").header("Idempotency-Key", KEY.toString())
				.contentType(MediaType.APPLICATION_JSON).content(body).exchange();
	}

	private static Order order() {
		return Order.place(OrderId.random(), List.of(new OrderLine(KEYBOARD, "Mechanical keyboard", 2, Money.of("249.00"))),
				ADDRESS, Instant.parse("2026-12-17T12:00:00Z"));
	}
}
