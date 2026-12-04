package com.study.payment.pg.mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;

import com.study.payment.pg.PgRejectedException;
import com.study.payment.pg.PgResultUnknownException;
import com.study.payment.pg.dto.PgCancelCommand;
import com.study.payment.pg.dto.PgConfirmCommand;
import com.study.payment.pg.dto.PgPayment;
import com.study.payment.pg.dto.PgPaymentStatus;
import org.junit.jupiter.api.Test;

class MockPgClientTest {

	private final MockPgClient client = new MockPgClient(Clock.systemUTC());

	@Test
	void confirmedPaymentCanBeQueried() {
		PgPayment confirmed = client.confirm(command("pk-1"));

		assertThat(confirmed.status()).isEqualTo(PgPaymentStatus.DONE);
		assertThat(client.get("pk-1")).isEqualTo(confirmed);
	}

	@Test
	void rejectionIsNotStored() {
		String key = MockPgClient.REJECT_PREFIX + "1";

		assertThatThrownBy(() -> client.confirm(command(key))).isInstanceOf(PgRejectedException.class);
		assertThatThrownBy(() -> client.get(key)).isInstanceOf(PgRejectedException.class);
	}

	@Test
	void timeoutBeforeApprovalLeavesNothingAtPg() {
		String key = MockPgClient.TIMEOUT_PREFIX + "1";

		assertThatThrownBy(() -> client.confirm(command(key))).isInstanceOf(PgResultUnknownException.class);
		assertThatThrownBy(() -> client.get(key)).isInstanceOf(PgRejectedException.class);
	}

	@Test
	void timeoutAfterApprovalIsVisibleByQuery() {
		String key = MockPgClient.TIMEOUT_APPROVED_PREFIX + "1";

		assertThatThrownBy(() -> client.confirm(command(key))).isInstanceOf(PgResultUnknownException.class);
		assertThat(client.get(key).status()).isEqualTo(PgPaymentStatus.DONE);
	}

	@Test
	void duplicateConfirmIsUnknown() {
		client.confirm(command("pk-1"));

		assertThatThrownBy(() -> client.confirm(command("pk-1"))).isInstanceOf(PgResultUnknownException.class);
	}

	@Test
	void cancelsPartiallyThenFully() {
		client.confirm(command("pk-1"));

		PgPayment partial = client.cancel(new PgCancelCommand("pk-1", "reason", 3_000L));
		assertThat(partial.status()).isEqualTo(PgPaymentStatus.PARTIAL_CANCELED);
		assertThat(partial.balanceAmount()).isEqualTo(7_000);
		assertThatThrownBy(() -> client.cancel(new PgCancelCommand("pk-1", "reason", 7_001L)))
			.isInstanceOf(PgRejectedException.class);

		PgPayment full = client.cancel(new PgCancelCommand("pk-1", "reason", null));
		assertThat(full.status()).isEqualTo(PgPaymentStatus.CANCELED);
		assertThat(full.balanceAmount()).isZero();
		assertThat(full.totalAmount()).isEqualTo(10_000);
		assertThatThrownBy(() -> client.cancel(new PgCancelCommand("pk-1", "reason", null)))
			.isInstanceOf(PgResultUnknownException.class);
	}

	private PgConfirmCommand command(String paymentKey) {
		return new PgConfirmCommand(paymentKey, "ORD-123456", 10_000);
	}

}
