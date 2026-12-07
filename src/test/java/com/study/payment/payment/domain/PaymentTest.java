package com.study.payment.payment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class PaymentTest {

	@Test
	void approvesOnlyFromInProgress() {
		Payment payment = new Payment(1L, "key", 10_000);
		assertThatIllegalStateException().isThrownBy(() -> payment.approve("카드", Instant.EPOCH));

		payment.start();
		payment.approve("카드", Instant.EPOCH);

		assertThat(payment.getStatus()).isEqualTo(PaymentStatus.DONE);
		assertThatIllegalStateException().isThrownBy(payment::fail);
		assertThatIllegalStateException().isThrownBy(payment::start);
	}

	@Test
	void failedPaymentCannotBeApproved() {
		Payment payment = new Payment(1L, "key", 10_000);
		payment.start();
		payment.fail();

		assertThatIllegalStateException().isThrownBy(() -> payment.approve("카드", Instant.EPOCH));
	}

}
