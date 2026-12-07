package com.study.payment.order.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class OrderTest {

	@Test
	void createCalculatesAmountAndStartsAsCreated() {
		Order order = Order.create(1L, 10_000, 3);

		assertThat(order.getAmount()).isEqualTo(30_000);
		assertThat(order.getStatus()).isEqualTo(OrderStatus.CREATED);
		assertThat(order.getOrderNo()).matches("ORD-[0-9a-f]{32}");
	}

	@Test
	void paysOnlyOnceFromCreated() {
		Order order = Order.create(1L, 10_000, 1);
		order.pay();

		assertThat(order.getStatus()).isEqualTo(OrderStatus.PAID);
		assertThatThrownBy(order::fail).isInstanceOf(IllegalStateException.class);
		assertThatThrownBy(order::pay).isInstanceOf(IllegalStateException.class);
	}

	@Test
	void rejectsAmountOverflow() {
		assertThatThrownBy(() -> Order.create(1L, Long.MAX_VALUE, 2))
			.isInstanceOf(ArithmeticException.class);
	}

	@Test
	void rejectsNonPositiveQuantity() {
		assertThatThrownBy(() -> Order.create(1L, 10_000, 0))
			.isInstanceOf(IllegalArgumentException.class);
	}

}
