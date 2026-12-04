package com.study.payment.order.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.study.payment.common.error.BusinessException;
import com.study.payment.support.IntegrationTest;
import com.study.payment.support.ProductFixture;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * S1의 read-modify-write 재고 차감이 동시 요청에서 초과 판매를 일으키는지 확인한다.
 * 올바른 동작을 단언하므로 동시성 제어를 넣기 전(S4)에는 실패한다.
 */
@Disabled("S1의 알려진 한계. S3에서 재현·측정하고 S4에서 활성화한다 (ADR-0003)")
@IntegrationTest
class OversellReproductionTest {

	private static final int STOCK = 10;
	private static final int REQUESTS = 100;

	@Autowired
	OrderService orderService;

	@Autowired
	ProductFixture products;

	@Autowired
	JdbcTemplate jdbc;

	@Test
	void concurrentOrdersNeverExceedStock() throws Exception {
		long productId = products.create(10_000, STOCK);
		CountDownLatch start = new CountDownLatch(1);
		List<Future<Boolean>> results = new ArrayList<>();

		try (ExecutorService executor = Executors.newFixedThreadPool(REQUESTS)) {
			for (int i = 0; i < REQUESTS; i++) {
				results.add(executor.submit(() -> {
					start.await();
					try {
						orderService.create(productId, 1);
						return true;
					}
					catch (BusinessException e) {
						return false;
					}
				}));
			}
			start.countDown();
		}

		int succeeded = 0;
		for (Future<Boolean> result : results) {
			if (result.get()) {
				succeeded++;
			}
		}
		Map<String, Object> stock = jdbc.queryForMap("SELECT available, reserved FROM stock WHERE product_id = ?",
				productId);
		int reservedByRows = jdbc.queryForObject("""
				SELECT coalesce(sum(r.quantity), 0)
				FROM stock_reservation r JOIN orders o ON o.id = r.order_id
				WHERE o.product_id = ?""", Integer.class, productId);

		assertThat(succeeded).as("성공한 주문 수 (stock=%s, row=%s)", stock, reservedByRows)
			.isLessThanOrEqualTo(STOCK);
		assertThat((int) stock.get("available") + reservedByRows).isEqualTo(STOCK);
	}

}
