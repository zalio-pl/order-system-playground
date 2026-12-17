package dev.playground.orders.order.web;

import dev.playground.orders.order.IdempotencyKeyReusedException;
import dev.playground.orders.order.OrderRuleViolationException;
import dev.playground.orders.order.PriceChangedException;
import dev.playground.orders.order.UnknownProductException;
import dev.playground.orders.order.web.api.model.FieldErrorDto;
import java.net.URI;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice(assignableTypes = OrdersController.class)
class OrderProblemHandler extends ResponseEntityExceptionHandler {

	@ExceptionHandler
	ProblemDetail priceChanged(PriceChangedException e) {
		var problem = problem(HttpStatus.CONFLICT, "price-changed", "Prices changed", e.getMessage());
		problem.setProperty("issues", e.changes().stream().map(OrderApiMapper::lineIssue).toList());
		return problem;
	}

	@ExceptionHandler
	ProblemDetail unknownProduct(UnknownProductException e) {
		return problem(HttpStatus.UNPROCESSABLE_CONTENT, "unknown-product", "Unknown product", e.getMessage());
	}

	@ExceptionHandler
	ProblemDetail idempotencyKeyReused(IdempotencyKeyReusedException e) {
		return problem(HttpStatus.UNPROCESSABLE_CONTENT, "idempotency-key-reused", "Idempotency-Key reused", e.getMessage());
	}

	@ExceptionHandler
	ProblemDetail ruleViolation(OrderRuleViolationException e) {
		return validationFailed(List.of(new FieldErrorDto(e.rule(), e.getMessage())));
	}

	@ExceptionHandler
	ProblemDetail concurrentUpdate(ObjectOptimisticLockingFailureException e) {
		return problem(HttpStatus.CONFLICT, "concurrent-update", "Concurrent update",
				"Stock changed while the order was being placed. Retry with the same Idempotency-Key.");
	}

	@ExceptionHandler
	ProblemDetail notFound(OrderNotFoundException e) {
		return problem(HttpStatus.NOT_FOUND, "order-not-found", "Order not found", e.getMessage());
	}

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		var errors = e.getBindingResult().getFieldErrors().stream()
				.map(f -> new FieldErrorDto(f.getField(), f.getDefaultMessage()))
				.toList();
		return ResponseEntity.badRequest().body(validationFailed(errors));
	}

	@Override
	protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException e,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		var errors = e.getParameterValidationResults().stream()
				.flatMap(r -> r.getResolvableErrors().stream()
						.map(err -> new FieldErrorDto(r.getMethodParameter().getParameterName(), err.getDefaultMessage())))
				.toList();
		return ResponseEntity.badRequest().body(validationFailed(errors));
	}

	private static ProblemDetail validationFailed(List<FieldErrorDto> errors) {
		var problem = problem(HttpStatus.BAD_REQUEST, "validation-failed", "Validation failed", "The request is invalid.");
		problem.setProperties(Map.of("errors", errors));
		return problem;
	}

	private static ProblemDetail problem(HttpStatus status, String type, String title, String detail) {
		var problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setType(URI.create("/problems/" + type));
		problem.setTitle(title);
		return problem;
	}
}
