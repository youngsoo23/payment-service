package com.study.payment.inventory.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.study.payment.common.error.BusinessException;
import com.study.payment.common.error.ErrorCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class StockTest {

	@Test
	void reserveMovesAvailableToReserved() {
		Stock stock = new Stock(1L, 10);

		stock.reserve(3);

		assertThat(stock.getAvailable()).isEqualTo(7);
		assertThat(stock.getReserved()).isEqualTo(3);
		assertThat(stock.getTotal()).isEqualTo(10);
	}

	@Test
	void rejectsReservationBeyondAvailable() {
		Stock stock = new Stock(1L, 2);

		assertThatThrownBy(() -> stock.reserve(3)).isInstanceOfSatisfying(BusinessException.class,
				e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.OUT_OF_STOCK));
		assertThat(stock.getAvailable()).isEqualTo(2);
		assertThat(stock.getReserved()).isZero();
	}

	@ParameterizedTest
	@ValueSource(ints = { 0, -1 })
	void rejectsNonPositiveQuantity(int quantity) {
		Stock stock = new Stock(1L, 2);

		assertThatThrownBy(() -> stock.reserve(quantity)).isInstanceOf(IllegalArgumentException.class);
	}

}
