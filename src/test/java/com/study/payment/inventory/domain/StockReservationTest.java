package com.study.payment.inventory.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class StockReservationTest {

	@Test
	void changesOnlyOnceFromReserved() {
		StockReservation reservation = new StockReservation(1L, 1, Instant.EPOCH);
		reservation.confirm();

		assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.CONFIRMED);
		assertThatIllegalStateException().isThrownBy(reservation::release);
		assertThatIllegalStateException().isThrownBy(reservation::confirm);
	}

	@Test
	void confirmAndReleaseAdjustStock() {
		Stock stock = new Stock(1L, 10);
		stock.reserve(5);

		stock.confirm(2);
		stock.release(3);

		assertThat(stock.getTotal()).isEqualTo(10);
		assertThat(stock.getAvailable()).isEqualTo(8);
		assertThat(stock.getReserved()).isZero();
		assertThatIllegalStateException().isThrownBy(() -> stock.release(1));
	}

}
