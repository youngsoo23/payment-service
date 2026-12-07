package com.study.payment.payment.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.study.payment.order.application.CreatedOrder;
import com.study.payment.order.application.OrderService;
import com.study.payment.pg.PgClient;
import com.study.payment.pg.dto.PgConfirmCommand;
import com.study.payment.support.IntegrationTest;
import com.study.payment.support.ProductFixture;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@IntegrationTest
class PaymentApiTest {

	@Autowired
	MockMvc mockMvc;

	@Autowired
	ProductFixture products;

	@Autowired
	OrderService orderService;

	@Autowired
	JdbcTemplate jdbc;

	@MockitoSpyBean
	PgClient pgClient;

	@Test
	void confirmsPaymentAndStock() throws Exception {
		long productId = products.create(10_000, 5);
		CreatedOrder order = orderService.create(productId, 2);
		String key = key("ok-");

		confirm(key, order.orderNo(), 20_000).andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("DONE"));

		mockMvc.perform(get("/api/payments/{key}", key))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("DONE"))
			.andExpect(jsonPath("$.amount").value(20_000))
			.andExpect(jsonPath("$.approvedAt").isNotEmpty());
		assertState(order, productId, "PAID", "CONFIRMED", 3, 0);
		assertThat(historyOf(key)).containsEntry("type", "CONFIRM")
			.containsEntry("from_status", "IN_PROGRESS")
			.containsEntry("to_status", "DONE")
			.containsEntry("pg_status", "DONE");
	}

	@Test
	void releasesStockWhenPgRejects() throws Exception {
		long productId = products.create(10_000, 5);
		CreatedOrder order = orderService.create(productId, 2);
		String key = key("mock-reject-");

		confirm(key, order.orderNo(), 20_000).andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.code").value("PAYMENT_REJECTED"));

		assertState(order, productId, "FAILED", "RELEASED", 5, 0);
		assertThat(statusOf(key)).isEqualTo("FAILED");
		assertThat(historyOf(key)).containsEntry("to_status", "FAILED");
	}

	@ParameterizedTest
	@ValueSource(strings = { "mock-timeout-", "mock-timeout-approved-" })
	void staysInProgressWhenResultIsUnknown(String prefix) throws Exception {
		long productId = products.create(10_000, 5);
		CreatedOrder order = orderService.create(productId, 1);
		String key = key(prefix);

		confirm(key, order.orderNo(), 10_000).andExpect(status().isAccepted())
			.andExpect(jsonPath("$.status").value("IN_PROGRESS"));

		assertState(order, productId, "CREATED", "RESERVED", 4, 1);
		assertThat(statusOf(key)).isEqualTo("IN_PROGRESS");
	}

	@Test
	void rejectsAmountMismatchBeforeCallingPg() throws Exception {
		CreatedOrder order = orderService.create(products.create(10_000, 5), 1);

		confirm(key("ok-"), order.orderNo(), 1).andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("AMOUNT_MISMATCH"));

		verify(pgClient, never()).confirm(any());
	}

	@Test
	void rejectsSecondPaymentForSameOrder() throws Exception {
		CreatedOrder unknown = orderService.create(products.create(10_000, 5), 1);
		confirm(key("mock-timeout-"), unknown.orderNo(), 10_000).andExpect(status().isAccepted());
		confirm(key("ok-"), unknown.orderNo(), 10_000).andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("PAYMENT_ALREADY_REQUESTED"));

		CreatedOrder paid = orderService.create(products.create(10_000, 5), 1);
		confirm(key("ok-"), paid.orderNo(), 10_000).andExpect(status().isOk());
		confirm(key("ok-"), paid.orderNo(), 10_000).andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("INVALID_ORDER_STATE"));
	}

	@Test
	void callsPgOutsideTransaction() throws Exception {
		CreatedOrder order = orderService.create(products.create(10_000, 5), 1);
		AtomicBoolean inTransaction = new AtomicBoolean(true);
		doAnswer(invocation -> {
			inTransaction.set(TransactionSynchronizationManager.isActualTransactionActive());
			return invocation.callRealMethod();
		}).when(pgClient).confirm(any(PgConfirmCommand.class));

		confirm(key("ok-"), order.orderNo(), 10_000).andExpect(status().isOk());

		assertThat(inTransaction).isFalse();
	}

	@Test
	void returnsNotFound() throws Exception {
		confirm(key("ok-"), "ORD-unknown", 10_000).andExpect(status().isNotFound())
			.andExpect(jsonPath("$.code").value("ORDER_NOT_FOUND"));
		mockMvc.perform(get("/api/payments/{key}", "unknown"))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.code").value("PAYMENT_NOT_FOUND"));
	}

	private static String key(String prefix) {
		return prefix + UUID.randomUUID();
	}

	private ResultActions confirm(String paymentKey, String orderNo, long amount) throws Exception {
		String body = """
				{"paymentKey": "%s", "orderNo": "%s", "amount": %d}""".formatted(paymentKey, orderNo, amount);
		return mockMvc.perform(post("/api/payments/confirm").contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private void assertState(CreatedOrder order, long productId, String orderStatus, String reservationStatus,
			int available, int reserved) {
		assertThat(jdbc.queryForMap("""
				SELECT o.status AS order_status, r.status AS reservation_status
				FROM orders o JOIN stock_reservation r ON r.order_id = o.id
				WHERE o.order_no = ?""", order.orderNo()))
			.containsEntry("order_status", orderStatus)
			.containsEntry("reservation_status", reservationStatus);
		assertThat(jdbc.queryForMap("SELECT available, reserved FROM stock WHERE product_id = ?", productId))
			.containsEntry("available", available)
			.containsEntry("reserved", reserved);
	}

	private String statusOf(String paymentKey) {
		return jdbc.queryForObject("SELECT status FROM payment WHERE payment_key = ?", String.class, paymentKey);
	}

	private Map<String, Object> historyOf(String paymentKey) {
		return jdbc.queryForMap("""
				SELECT h.type, h.from_status, h.to_status, h.pg_response ->> 'status' AS pg_status
				FROM payment_history h JOIN payment p ON p.id = h.payment_id
				WHERE p.payment_key = ?""", paymentKey);
	}

}
