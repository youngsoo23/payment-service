package com.study.payment.order.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.study.payment.support.IntegrationTest;
import com.study.payment.support.ProductFixture;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@IntegrationTest
class OrderApiTest {

	@Autowired
	MockMvc mockMvc;

	@Autowired
	ProductFixture products;

	@Autowired
	JdbcTemplate jdbc;

	@Test
	void createsOrderAndReservesStock() throws Exception {
		long productId = products.create(10_000, 5);
		Instant before = Instant.now();

		order("{\"productId\": %d, \"quantity\": 2}".formatted(productId))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.orderNo").isNotEmpty())
			.andExpect(jsonPath("$.amount").value(20_000));

		assertThat(stockOf(productId)).containsEntry("available", 3).containsEntry("reserved", 2);
		Map<String, Object> reservation = jdbc.queryForMap("""
				SELECT r.status, r.quantity, r.expires_at
				FROM stock_reservation r JOIN orders o ON o.id = r.order_id
				WHERE o.product_id = ?""", productId);
		assertThat(reservation).containsEntry("status", "RESERVED").containsEntry("quantity", 2);
		assertThat(((Timestamp) reservation.get("expires_at")).toInstant())
			.isBetween(before.plus(Duration.ofMinutes(9)), Instant.now().plus(Duration.ofMinutes(11)));
	}

	@Test
	void recordsAuditColumns() throws Exception {
		long productId = products.create(10_000, 5);
		Map<String, Object> before = auditOf(productId);

		order("{\"productId\": %d, \"quantity\": 1}".formatted(productId)).andExpect(status().isCreated());

		Map<String, Object> after = auditOf(productId);
		assertThat(after).containsEntry("creator", "SYSTEM").containsEntry("updator", "SYSTEM");
		assertThat(after.get("created_at")).isEqualTo(before.get("created_at"));
		assertThat((Timestamp) after.get("updated_at")).isAfter((Timestamp) before.get("updated_at"));
		assertThat(jdbc.queryForObject("""
				SELECT count(*) FROM orders o JOIN stock_reservation r ON r.order_id = o.id
				WHERE o.product_id = ? AND o.creator = 'SYSTEM' AND r.creator = 'SYSTEM'""", Integer.class, productId))
			.isOne();
	}

	@Test
	void rollsBackOrderWhenStockIsInsufficient() throws Exception {
		long productId = products.create(10_000, 1);

		order("{\"productId\": %d, \"quantity\": 2}".formatted(productId))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("OUT_OF_STOCK"));

		assertThat(stockOf(productId)).containsEntry("available", 1).containsEntry("reserved", 0);
		assertThat(jdbc.queryForObject("SELECT count(*) FROM orders WHERE product_id = ?", Integer.class, productId))
			.isZero();
	}

	@ParameterizedTest
	@ValueSource(strings = { "{\"productId\": 1, \"quantity\": 0}", "{\"productId\": 1}", "{\"quantity\": 1}", "{" })
	void rejectsInvalidRequest(String body) throws Exception {
		order(body).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
	}

	@Test
	void returnsNotFoundForUnknownProduct() throws Exception {
		order("{\"productId\": %d, \"quantity\": 1}".formatted(Long.MAX_VALUE))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));
	}

	private ResultActions order(String body) throws Exception {
		return mockMvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private Map<String, Object> auditOf(long productId) {
		return jdbc.queryForMap("SELECT created_at, creator, updated_at, updator FROM stock WHERE product_id = ?",
				productId);
	}

	private Map<String, Object> stockOf(long productId) {
		return jdbc.queryForMap("SELECT available, reserved FROM stock WHERE product_id = ?", productId);
	}

}
