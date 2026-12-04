package com.study.payment.pg.mock;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.study.payment.pg.PgClient;
import com.study.payment.pg.PgRejectedException;
import com.study.payment.pg.PgResultUnknownException;
import com.study.payment.pg.dto.PgCancelCommand;
import com.study.payment.pg.dto.PgConfirmCommand;
import com.study.payment.pg.dto.PgPayment;
import com.study.payment.pg.dto.PgPaymentStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.json.JsonMapper;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** 메모리 기반 가짜 PG. 승인 시나리오는 paymentKey 접두사로 고른다. 재시작하면 상태가 사라진다. */
@Component
@Profile("!toss")
public class MockPgClient implements PgClient {

	public static final String REJECT_PREFIX = "mock-reject-";

	/** 응답이 없고 PG에도 반영되지 않는다. */
	public static final String TIMEOUT_PREFIX = "mock-timeout-";

	/** PG에는 승인됐지만 응답이 유실된다. */
	public static final String TIMEOUT_APPROVED_PREFIX = "mock-timeout-approved-";

	private static final Logger log = LoggerFactory.getLogger(MockPgClient.class);

	private final JsonMapper jsonMapper = JsonMapper.builder().build();

	private final Map<String, PgPayment> payments = new ConcurrentHashMap<>();

	private final Clock clock;

	public MockPgClient(Clock clock) {
		this.clock = clock;
		log.warn("MockPgClient is active: no real PG calls are made. Use the 'toss' profile for the Toss test API.");
	}

	@Override
	public PgPayment confirm(PgConfirmCommand command) {
		String key = command.paymentKey();
		if (key.startsWith(REJECT_PREFIX)) {
			throw rejected("REJECT_CARD_PAYMENT", "mock rejection");
		}
		if (key.startsWith(TIMEOUT_PREFIX) && !key.startsWith(TIMEOUT_APPROVED_PREFIX)) {
			throw new PgResultUnknownException(null, "mock timeout");
		}
		PgPayment approved = payment(key, command.orderId(), PgPaymentStatus.DONE, command.amount(), command.amount(),
				OffsetDateTime.ofInstant(clock.instant(), ZoneOffset.UTC).truncatedTo(ChronoUnit.SECONDS));
		if (payments.putIfAbsent(key, approved) != null) {
			throw new PgResultUnknownException("ALREADY_PROCESSED_PAYMENT", "already processed");
		}
		if (key.startsWith(TIMEOUT_APPROVED_PREFIX)) {
			throw new PgResultUnknownException(null, "mock timeout after approval");
		}
		return approved;
	}

	@Override
	public PgPayment get(String paymentKey) {
		PgPayment payment = payments.get(paymentKey);
		if (payment == null) {
			throw rejected("NOT_FOUND_PAYMENT", "payment not found");
		}
		return payment;
	}

	@Override
	public PgPayment cancel(PgCancelCommand command) {
		PgPayment canceled = payments.computeIfPresent(command.paymentKey(), (key, current) -> {
			if (current.balanceAmount() == 0) {
				throw new PgResultUnknownException("ALREADY_CANCELED_PAYMENT", "already canceled");
			}
			long amount = command.cancelAmount() == null ? current.balanceAmount() : command.cancelAmount();
			if (amount > current.balanceAmount()) {
				throw rejected("NOT_CANCELABLE_AMOUNT", "amount exceeds balance");
			}
			long balance = current.balanceAmount() - amount;
			return payment(key, current.orderId(),
					balance == 0 ? PgPaymentStatus.CANCELED : PgPaymentStatus.PARTIAL_CANCELED, current.totalAmount(),
					balance, current.approvedAt());
		});
		if (canceled == null) {
			throw rejected("NOT_FOUND_PAYMENT", "payment not found");
		}
		return canceled;
	}

	private PgPayment payment(String paymentKey, String orderId, PgPaymentStatus status, long totalAmount,
			long balanceAmount, OffsetDateTime approvedAt) {
		String method = "카드";
		String raw = jsonMapper.writeValueAsString(Map.of("paymentKey", paymentKey, "orderId", orderId, "status",
				status.name(), "totalAmount", totalAmount, "balanceAmount", balanceAmount, "method", method,
				"approvedAt", approvedAt.toString()));
		return new PgPayment(paymentKey, orderId, status, totalAmount, balanceAmount, method, approvedAt, raw);
	}

	private PgRejectedException rejected(String code, String message) {
		return new PgRejectedException(code, message,
				jsonMapper.writeValueAsString(Map.of("code", code, "message", message)));
	}

}
